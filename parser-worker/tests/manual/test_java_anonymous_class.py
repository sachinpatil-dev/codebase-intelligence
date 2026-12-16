import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class NotificationService {

    public void sendNotification() {

        Runnable task = new Runnable() {
            @Override
            public void run() {
                System.out.println("Notification sent");
            }
        };

        task.run();
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "AnonymousClassTest.java",
    source_code
)

result = {
    "declarations": extractor.extract_java_declarations(
        parsed["syntax_tree"]
    ),
    "methods": extractor.extract_java_methods(
        parsed["syntax_tree"]
    ),
    "method_calls": extractor.extract_java_method_calls(
        parsed["syntax_tree"]
    )
}

print(json.dumps(result, indent=4))
