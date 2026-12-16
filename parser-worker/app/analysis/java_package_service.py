class JavaPackageService:

    def extract_package(self, syntax_tree) -> str | None:

        if syntax_tree is None:
            return None

        root_node = syntax_tree.root_node

        for node in root_node.named_children:

            if node.type != "package_declaration":
                continue

            package_node = next(
                (
                    child
                    for child in node.named_children
                    if child.type in {
                        "scoped_identifier",
                        "identifier"
                    }
                ),
                None
            )

            if package_node is None:
                return None

            return package_node.text.decode("utf-8")

        return None
