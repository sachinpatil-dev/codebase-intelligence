import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.exception_extractor import JavaExceptionExtractor


source_code = """
import java.io.*;

class ExceptionTest {

    public void process() {

        try {
            int result = 10 / 0;
        } catch (ArithmeticException e) {
            System.out.println(e.getMessage());
        } catch (NullPointerException | IllegalArgumentException e) {
            System.out.println("Invalid input");
        } finally {
            System.out.println("Cleanup");
        }

        try (FileReader reader = new FileReader("test.txt")) {
            reader.read();
        } catch (IOException e) {
            e.printStackTrace();
        }

        try {
            try {
                throw new RuntimeException();
            } catch (RuntimeException e) {
                System.out.println("Nested catch");
            }
        } catch (Exception e) {
            System.out.println("Outer catch");
        }
    }
}
"""

parser_service = CodeParsingService()
extractor = JavaExceptionExtractor()

parsed = parser_service.parse_file(
    "ExceptionTest.java",
    source_code
)

result = extractor.extract_exceptions(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
