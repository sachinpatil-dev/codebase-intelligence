import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
@interface Info {
    String value();
}

@Deprecated
@SuppressWarnings("unchecked")
@Info("Student")
public class Student {

    @Deprecated
    private String name;

    public void display(
        @SuppressWarnings("unused") String message
    ) {
        System.out.println(message);
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file("AnnotationTest.java", source_code)

result = extractor.extract_java_annotations(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
