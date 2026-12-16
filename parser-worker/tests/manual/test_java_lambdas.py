import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class LambdaTest {

    public void execute() {

        Runnable task = () -> {
            System.out.println("Running");
        };

        task.run();

        Calculator calculator = (a, b) -> a + b;

        Runnable simple = () -> System.out.println("Simple");
    }
}

interface Calculator {
    int calculate(int a, int b);
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "LambdaTest.java",
    source_code
)

result = extractor.extract_java_lambdas(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
