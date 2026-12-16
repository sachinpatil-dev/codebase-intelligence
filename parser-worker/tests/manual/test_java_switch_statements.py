from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService
import json

source_code = """
class SwitchStatementTest {

    public void process(int status) {
        switch (status) {
            case 1:
                System.out.println("Active");
                break;

            case 2:
                System.out.println("Inactive");
                break;

            default:
                System.out.println("Unknown");
        }
    }
}
"""

parser = CodeParsingService()
parsed = parser.parse_file("SwitchStatementTest.java", source_code)

service = ASTExtractionService()

result = service.extract_java_switch_statements(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
