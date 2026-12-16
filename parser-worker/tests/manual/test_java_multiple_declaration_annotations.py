import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService

source_code = """
@Entity
class Student {

    @Id
    private Long id;

    @Column(name = "student_name")
    private String name;

    @Override
    public String toString() {
        return name;
    }
}

@Service
class StudentService {

    @Deprecated
    public void process() {
    }
}
"""

parser = CodeParsingService()
result = parser.parse_file("MultipleDeclarationAnnotations.java", source_code)

extractor = ASTExtractionService()
annotations = extractor.extract_java_annotations(result["syntax_tree"])

print(json.dumps(annotations, indent=4))
