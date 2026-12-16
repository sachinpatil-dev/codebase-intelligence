
import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
package com.example;

class Animal {
}

interface Flyable {
}

interface Swimmable {
}

class Bird extends Animal implements Flyable, Swimmable {
}

interface AdvancedFlyer extends Flyable {
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "InheritanceTest.java",
    source_code
)

result = extractor.extract_java_inheritance(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
