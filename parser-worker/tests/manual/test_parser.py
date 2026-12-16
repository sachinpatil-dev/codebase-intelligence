
from app.analysis.code_parsing_service import CodeParsingService


def main():

    service = CodeParsingService()

    source_code = """
public class HelloWorld {

    public static void main(String[] args) {

        System.out.println("Hello Codebase Intelligence");

    }
}
"""

    result = service.parse_file(
        "HelloWorld.java",
        source_code
    )

    print("========== PARSER TEST ==========")

    print("File Name:", result["file_name"])
    print("Extension:", result["extension"])
    print("Language:", result["language"])
    print("Grammar:", result["grammar"])
    print("Root Node:", result["root_node_type"])
    print("Syntax Errors:", result["has_syntax_errors"])

    print("================================")


if __name__ == "__main__":
    main()
