import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService

source_code = """
@Entity
class University {

    @Deprecated
    class Department {

        @Entity
        class Student {
        }
    }
}
"""

parser = CodeParsingService()
result = parser.parse_file("NestedClassAnnotations.java", source_code)

extractor = ASTExtractionService()
annotations = extractor.extract_java_annotations(result["syntax_tree"])

print(json.dumps(annotations, indent=4))
