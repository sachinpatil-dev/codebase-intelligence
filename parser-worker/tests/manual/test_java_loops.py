import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.loop_extractor import JavaLoopExtractor


source_code = """
class LoopTest {

    public void testLoops(int[] numbers) {

        for (int i = 0; i < 10; i++) {
            System.out.println(i);
        }

        for (int number : numbers) {
            System.out.println(number);
        }

        while (true) {
            break;
        }

        do {
            System.out.println("Running");
        } while (false);

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 2; j++) {
                System.out.println(i + j);
            }
        }
    }
}
"""

parser_service = CodeParsingService()

parsed = parser_service.parse_file(
    "LoopTest.java",
    source_code
)

extractor = JavaLoopExtractor()

result = extractor.extract_loops(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
