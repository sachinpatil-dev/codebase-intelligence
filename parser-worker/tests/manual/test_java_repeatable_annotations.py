import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService

source_code = """
@Tag("backend")
@Tag("java")
class StudentService {
}
"""

parser = CodeParsingService()
result = parser.parse_file("RepeatableAnnotations.java", source_code)

extractor = ASTExtractionService()
annotations = extractor.extract_java_annotations(result["syntax_tree"])

print(json.dumps(annotations, indent=4))
