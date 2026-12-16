import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
import java.util.List;
import java.util.Map;
import java.util.Optional;

class StudentService {

    private int age;
    private String[] names;
    private List<String> subjects;
    private Map<String, List<Integer>> scores;

    public Optional<Student> findStudent(Long id) {
        return null;
    }

    public void updateStudent(String name, int age) {
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "TypeExtractionTest.java",
    source_code
)

result = extractor.extract_java_types(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
