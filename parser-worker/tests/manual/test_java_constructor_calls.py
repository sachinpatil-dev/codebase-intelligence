import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class Person {

    public Person() {
        this("Unknown");
    }

    public Person(String name) {
    }
}

class Student extends Person {

    public Student() {
        super();
    }

    public Student(String name) {
        super(name);
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "ConstructorCallsTest.java",
    source_code
)

result = extractor.extract_java_method_calls(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
