import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
package com.example;

@Entity
@Table(name = "students")
public class Student {

    @Id
    private Long id;

    @Override
    public String toString() {
        return "Student";
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "AnnotationTest.java",
    source_code
)

result = extractor.extract_java_annotations(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
