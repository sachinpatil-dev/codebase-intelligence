import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService

source_code = """
@Table(name = "students", schema = "college")
class Student {

    @Column(name = "student_name", nullable = false)
    private String name;
}
"""

parser = CodeParsingService()
result = parser.parse_file("NamedAnnotations.java", source_code)

extractor = ASTExtractionService()
annotations = extractor.extract_java_annotations(result["syntax_tree"])

print(json.dumps(annotations, indent=4))
