import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.java.synchronization_extractor import JavaSynchronizationExtractor


source_code = """
class SynchronizationTest {

    private final Object lock = new Object();

    public synchronized void synchronizedMethod() {
        System.out.println("Synchronized method");
    }

    public void synchronizedBlock() {
        synchronized (lock) {
            System.out.println("Inside synchronized block");
        }
    }

    public void assertions(int value) {
        assert value > 0;
        assert value < 100 : "Value must be less than 100";
    }
}
"""

parser_service = CodeParsingService()
extractor = JavaSynchronizationExtractor()

parsed = parser_service.parse_file(
    "SynchronizationTest.java",
    source_code
)

result = extractor.extract_synchronization(
    parsed["syntax_tree"],
    source_code
)

print(json.dumps(result, indent=4))
