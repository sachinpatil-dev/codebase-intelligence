from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService
import json

source_code = """
class SwitchExpressionTest {

    public String getStatus(int status) {

        return switch (status) {
            case 1 -> "Active";
            case 2 -> "Inactive";
            default -> "Unknown";
        };
    }
}
"""

parser = CodeParsingService()
parsed = parser.parse_file("SwitchExpressionTest.java", source_code)

service = ASTExtractionService()

result = service.extract_java_switch_expressions(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
