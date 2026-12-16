class LanguageRegistry:
    LANGUAGES = {'.java': {'name': 'Java', 'grammar': 'java'}, '.py': {'name': 'Python', 'grammar': 'python'}, '.cpp': {'name': 'C++', 'grammar': 'cpp'}, '.cc': {'name': 'C++', 'grammar': 'cpp'}, '.js': {'name': 'JavaScript', 'grammar': 'javascript'}, '.ts': {'name': 'TypeScript', 'grammar': 'typescript'}, '.go': {'name': 'Go', 'grammar': 'go'}}

    @classmethod
    def get_language(cls, extension):
        if not extension:
            return None
        return cls.LANGUAGES.get(extension.lower())

    @classmethod
    def is_supported(cls, extension):
        return cls.get_language(extension) is not None

    @classmethod
    def get_supported_extensions(cls):
        return list(cls.LANGUAGES.keys())
