import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.comment_extractor import JavaCommentExtractor


source_code = """
/**
 * Student documentation.
 */
public class Student {

    // Single-line comment
    private String name;

    /*
     * Multi-line comment
     */
    public void display() {
        System.out.println(name);
    }
}
"""

parser = CodeParsingService()
extractor = JavaCommentExtractor()

parsed = parser.parse_file("Student.java", source_code)

result = extractor.extract_comments(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
