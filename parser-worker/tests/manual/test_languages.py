from tree_sitter_language_pack import Pack

pack = Pack.new()

languages = [
    "java",
    "python",
    "cpp",
    "javascript",
    "typescript",
    "go"
]

for language in languages:
    try:
        parser = pack.parser(language)
        print(f"{language}: Parser loaded successfully")
    except Exception as error:
        print(f"{language}: Failed - {error}")