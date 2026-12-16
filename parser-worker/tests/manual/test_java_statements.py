import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.statement_extractor import JavaStatementExtractor


source_code = """
class StatementTest {

    public int calculate(int value) {

        if (value < 0) {
            return -1;
        }

        for (int i = 0; i < 10; i++) {
            if (i == 3) {
                continue;
            }

            if (i == 7) {
                break;
            }
        }

        outer:
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (j == 2) {
                    continue outer;
                }

                if (j == 4) {
                    break outer;
                }
            }
        }

        throw new IllegalArgumentException("Invalid value");
    }
}
"""

parser_service = CodeParsingService()

parsed = parser_service.parse_file(
    "StatementTest.java",
    source_code
)

extractor = JavaStatementExtractor()

result = extractor.extract_statements(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
