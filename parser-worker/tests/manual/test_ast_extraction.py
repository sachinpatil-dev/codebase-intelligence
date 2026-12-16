
import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
abstract class Student {

    private String name;

    public Student(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    private void setName(String name) {
        this.name = name;
    }

    public static int getStudentCount() {
        return 10;
    }

    public abstract void display();
}

interface Printable {
    void print();
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed_result = parser.parse_file("Test.java", source_code)

syntax_tree = parsed_result["syntax_tree"]

result = extractor.extract_java_methods(syntax_tree)

print(json.dumps(result, indent=4))
import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
public class Student {

    private String name;

    public static final int MAX_AGE = 100;

    protected int age;
}
"""

parsing_service = CodeParsingService()
ast_service = ASTExtractionService()

parsed = parsing_service.parse_file(
    "Student.java",
    source_code
)

result = ast_service.extract_java_fields(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
source_code = """
package com.example.student;

import java.util.List;
import java.util.Map;
import java.util.*;
import static java.lang.Math.PI;
import static java.util.Collections.sort;

public class Student {
}
"""

parsed = parsing_service.parse_file(
    "Student.java",
    source_code
)

result = ast_service.extract_java_imports(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))