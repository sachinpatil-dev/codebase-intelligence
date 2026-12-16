import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.array_extractor import JavaArrayExtractor


source_code = """
class ArrayTest {

    public void arrays() {

        int[] numbers = {10, 20, 30};

        int[] values = new int[5];

        int[][] matrix = new int[3][4];

        int[][] initialized = {
            {1, 2},
            {3, 4}
        };

        int first = numbers[0];

        matrix[1][2] = 100;

        int[][][] cube = new int[2][3][4];
    }
}
"""

parser_service = CodeParsingService()
extractor = JavaArrayExtractor()

parsed = parser_service.parse_file(
    "ArrayTest.java",
    source_code
)

result = extractor.extract_arrays(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
