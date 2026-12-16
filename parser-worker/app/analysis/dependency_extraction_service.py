
from tree_sitter import Tree


class DependencyExtractionService:

    IMPORT_NODE_TYPES = {
        "java": {"import_declaration"},
        "python": {"import_statement", "import_from_statement"},
        "cpp": {"preproc_include"},
        "javascript": {"import_statement", "export_statement"},
        "typescript": {"import_statement", "export_statement"},
        "go": {"import_spec"},
    }

    def extract_imports(
        self,
        syntax_tree: Tree,
        grammar: str,
        source_file_path: str
    ) -> dict:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        if grammar not in self.IMPORT_NODE_TYPES:
            raise ValueError("Unsupported grammar")

        imports = []

        self._visit_imports(
            syntax_tree.root_node,
            grammar,
            source_file_path,
            imports
        )

        return {
            "source_file": source_file_path,
            "total_imports": len(imports),
            "imports": imports
        }

    def _visit_imports(
        self,
        node,
        grammar: str,
        source_file_path: str,
        imports: list
    ) -> None:

        if node.type in self.IMPORT_NODE_TYPES[grammar]:

            import_data_list = self._get_import_data(node, grammar)

            for import_data in import_data_list:

                if not import_data.get("import_path"):
                    continue

                end_line = node.end_point.row + 1

                if (
                    grammar == "cpp"
                    and node.end_point.column == 0
                    and node.end_byte > node.start_byte
                ):
                    end_line -= 1

                item = {
                    "source_file": source_file_path,
                    "import_path": import_data["import_path"],
                    "import_type": grammar,
                    "start_line": node.start_point.row + 1,
                    "end_line": max(node.start_point.row + 1, end_line),
                    "is_resolved": False,
                    "target_file": None
                }

                if "imported_names" in import_data:
                    item["imported_names"] = import_data["imported_names"]

                imports.append(item)

        for child in node.named_children:
            self._visit_imports(
                child,
                grammar,
                source_file_path,
                imports
            )

    def _get_import_data(
        self,
        node,
        grammar: str
    ) -> list:

        if grammar == "python":

            if node.type == "import_from_statement":
                module_node = node.child_by_field_name("module_name")

                if module_node is None:
                    return []

                module_name = module_node.text.decode("utf-8")

                imported_names = [
                    child.text.decode("utf-8")
                    for index, child in enumerate(node.children)
                    if node.field_name_for_child(index) == "name"
                ]

                return [{
                    "import_path": module_name,
                    "imported_names": imported_names
                }]

            if node.type == "import_statement":

                import_data = []

                for child in node.named_children:

                    if child.type == "dotted_name":
                        import_data.append({
                            "import_path": child.text.decode("utf-8")
                        })

                    elif child.type == "aliased_import":

                        name_node = child.child_by_field_name("name")

                        if name_node is None and child.named_children:
                            name_node = child.named_children[0]

                        if name_node is not None:
                            import_data.append({
                                "import_path": name_node.text.decode("utf-8")
                            })

                return import_data

            return []

        import_path = self._get_non_python_import_path(node, grammar)

        if import_path:
            return [{"import_path": import_path}]

        return []

    def _get_non_python_import_path(
        self,
        node,
        grammar: str
    ) -> str | None:

        if grammar == "java":
            text = node.text.decode("utf-8").strip()
            return text.removeprefix("import").strip().rstrip(";").strip()

        if grammar == "cpp":
            path_node = node.child_by_field_name("path")

            if path_node is not None:
                return self._clean_path(path_node.text.decode("utf-8"))

        if grammar in {"javascript", "typescript"}:
            source_node = node.child_by_field_name("source")

            if source_node is not None:
                return self._clean_path(source_node.text.decode("utf-8"))

        if grammar == "go":
            path_node = node.child_by_field_name("path")

            if path_node is not None:
                return self._clean_path(path_node.text.decode("utf-8"))

        return None

    @staticmethod
    def _clean_path(value: str) -> str:
        return value.strip().strip("\"'")
