import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService

source_code = """
class Student {

    public void register(
        @NotNull String name,
        @Size(min = 2) String department
    ) {
    }
}
"""

parser = CodeParsingService()
result = parser.parse_file("ParameterAnnotations.java", source_code)

extractor = ASTExtractionService()
annotations = extractor.extract_java_annotations(result["syntax_tree"])

print(json.dumps(annotations, indent=4))
