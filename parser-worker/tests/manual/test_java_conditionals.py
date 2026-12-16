import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.control_flow_extractor import JavaControlFlowExtractor


source_code = """
class ConditionalTest {

    public void checkAge(int age) {

        if (age >= 18) {
            System.out.println("Adult");
        } else if (age >= 13) {
            System.out.println("Teenager");
        } else {
            System.out.println("Child");
        }

        if (age < 0) {
            System.out.println("Invalid age");
        }

        if (age == 0) {
            System.out.println("Zero");
        } else {
            System.out.println("Non-zero");
        }
    }
}
"""

parser_service = CodeParsingService()
parsed = parser_service.parse_file("ConditionalTest.java", source_code)

extractor = JavaControlFlowExtractor()

result = extractor.extract_if_statements(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
