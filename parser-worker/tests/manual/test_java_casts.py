import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.type_operation_extractor import JavaTypeOperationExtractor


source_code = """
class CastTest {

    public void test(Object value, double number) {

        int converted = (int) number;

        String text = (String) value;

        boolean result = value instanceof String;

        if (value instanceof String message) {
            System.out.println(message);
        }

        Object nested = (String) (Object) value;
    }
}
"""

parser_service = CodeParsingService()
extractor = JavaTypeOperationExtractor()

parsed = parser_service.parse_file(
    "CastTest.java",
    source_code
)

result = extractor.extract_type_operations(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
