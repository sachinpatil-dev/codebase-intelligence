from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService
import json

source_code = """
class AdvancedSwitchTest {

    public String getStatus(int status) {
        return switch (status) {
            case 1, 2 -> "Active";
            case 3 -> {
                String message = "Pending";
                yield message;
            }
            case 4 -> throw new IllegalArgumentException("Invalid");
            default -> "Unknown";
        };
    }
}
"""

parser = CodeParsingService()
parsed = parser.parse_file("AdvancedSwitchTest.java", source_code)

service = ASTExtractionService()

result = service.extract_java_switch_expressions(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
