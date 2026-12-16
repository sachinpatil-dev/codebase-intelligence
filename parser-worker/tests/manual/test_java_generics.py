import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class Box<T extends Number> {
    private T value;
}

class Repository<T, ID> {
    public java.util.List<T> findAll() {
        return null;
    }

    public <R> R convert(T input) {
        return null;
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "GenericsTest.java",
    source_code
)

result = extractor.extract_java_generics(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
