import ts from 'typescript';
import { readFileSync } from 'node:fs';
import { basename, relative, resolve } from 'node:path';

type Request = { tsconfig: string; sourceFiles?: string[] };
type Prop = { name: string; type: string; optional: boolean; defaultValue: string | null };
type Import = { moduleSpecifier: string; defaultImport: string | null; namespaceImport: string | null; namedImports: string[] };

const request = JSON.parse(readFileSync(0, 'utf8')) as Request;
if (!request.tsconfig) throw new Error('Request must include a tsconfig path.');
const configPath = resolve(request.tsconfig);
const parsed = ts.getParsedCommandLineOfConfigFile(configPath, {}, {
  ...ts.sys,
  onUnRecoverableConfigFileDiagnostic: (diagnostic) => {
    throw new Error(ts.flattenDiagnosticMessageText(diagnostic.messageText, '\n'));
  },
});
if (!parsed) throw new Error(`Could not parse TypeScript project ${configPath}`);
if (parsed.errors.length) throw new Error(parsed.errors.map((item) => ts.flattenDiagnosticMessageText(item.messageText, '\n')).join('\n'));

const program = ts.createProgram(parsed.fileNames, parsed.options);
const checker = program.getTypeChecker();
const selected = request.sourceFiles?.length
  ? new Set(request.sourceFiles.map((file) => resolve(file)))
  : undefined;
const sourceFiles = program.getSourceFiles()
  .filter((file) => parsed.fileNames.some((input) => resolve(input) === resolve(file.fileName))
    && !file.isDeclarationFile && (selected ? selected.has(resolve(file.fileName)) : /\.tsx?$/i.test(file.fileName)))
  .sort((left, right) => left.fileName.localeCompare(right.fileName));

const isExported = (node: ts.Node) => !!ts.canHaveModifiers(node)
  && !!ts.getModifiers(node)?.some((modifier) => modifier.kind === ts.SyntaxKind.ExportKeyword);
const initializerOf = (declaration: ts.Declaration | undefined) => {
  if (declaration && (ts.isPropertyDeclaration(declaration) || ts.isParameter(declaration)) && declaration.initializer) {
    return declaration.initializer.getText();
  }
  return null;
};
const importsOf = (source: ts.SourceFile): Import[] => source.statements
  .filter(ts.isImportDeclaration)
  .map((statement) => {
    const clause = statement.importClause;
    const bindings = clause?.namedBindings;
    return {
      moduleSpecifier: (statement.moduleSpecifier as ts.StringLiteral).text,
      defaultImport: clause?.name?.text ?? null,
      namespaceImport: bindings && ts.isNamespaceImport(bindings) ? bindings.name.text : null,
      namedImports: bindings && ts.isNamedImports(bindings)
        ? bindings.elements.map((element) => element.name.text).sort() : [],
    };
  }).sort((left, right) => left.moduleSpecifier.localeCompare(right.moduleSpecifier));
const projectRoot = ts.getDirectoryPath(configPath);

const components = sourceFiles.flatMap((source) => {
  const imports = importsOf(source);
  // Components are commonly declared locally and exported at the bottom of the
  // module (`export { Button }`), so modifier-only detection silently misses them.
  const explicitlyExportedNames = new Set(source.statements.flatMap((statement) => {
    if (!ts.isExportDeclaration(statement) || !statement.exportClause || !ts.isNamedExports(statement.exportClause)) return [];
    return statement.exportClause.elements.map((element) => element.propertyName?.text ?? element.name.text);
  }));
  const isModuleExported = (node: ts.Node) => {
    if (isExported(node)) return true;
    if (ts.isFunctionDeclaration(node)) return !!node.name && explicitlyExportedNames.has(node.name.text);
    if (ts.isVariableStatement(node)) return node.declarationList.declarations.some((declaration) =>
      ts.isIdentifier(declaration.name) && explicitlyExportedNames.has(declaration.name.text));
    return false;
  };
  const declarations = source.statements.flatMap((statement) => {
    if (!isModuleExported(statement)) return [];
    if (ts.isFunctionDeclaration(statement) && statement.name && /^[A-Z]/.test(statement.name.text)) {
      return [{ exportName: statement.name.text, node: statement as ts.Node, callable: statement as ts.Node }];
    }
    if (ts.isVariableStatement(statement)) {
      return statement.declarationList.declarations
        .filter((declaration) => ts.isIdentifier(declaration.name) && /^[A-Z]/.test(declaration.name.text))
        .map((declaration) => ({ exportName: (declaration.name as ts.Identifier).text, node: declaration as ts.Node,
          callable: declaration.initializer ?? declaration as ts.Node }));
    }
    return [];
  });
  return declarations.flatMap(({ exportName, node, callable }) => {
    const parameter = ts.isFunctionLike(callable) ? callable.parameters[0] : undefined;
    const signatureParameter = parameter ? undefined
      : checker.getSignaturesOfType(checker.getTypeAtLocation(callable), ts.SignatureKind.Call)[0]?.getParameters()[0];
    const parameterLocation = parameter ?? signatureParameter?.valueDeclaration ?? callable;
    const propsType = parameter ? checker.getTypeAtLocation(parameter)
      : signatureParameter ? checker.getTypeOfSymbolAtLocation(signatureParameter, parameterLocation) : undefined;
    const props: Prop[] = propsType ? checker.getPropertiesOfType(propsType).map((symbol) => {
      const property = symbol.valueDeclaration ?? symbol.declarations?.[0];
      return {
        name: symbol.getName(),
        type: checker.typeToString(checker.getTypeOfSymbolAtLocation(symbol, property ?? parameterLocation)),
        optional: (symbol.flags & ts.SymbolFlags.Optional) !== 0,
        defaultValue: initializerOf(property),
      };
    }).sort((left, right) => left.name.localeCompare(right.name)) : [];
    const elements = new Map<string, Set<string>>();
    const visit = (node: ts.Node) => {
      if (ts.isJsxOpeningElement(node) || ts.isJsxSelfClosingElement(node)) {
        const tagName = node.tagName.getText(source);
        const classes = elements.get(tagName) ?? new Set<string>();
        const classAttribute = node.attributes.properties.find((attribute): attribute is ts.JsxAttribute =>
          ts.isJsxAttribute(attribute) && ['className', 'class'].includes(attribute.name.getText(source)));
        const initializer = classAttribute?.initializer;
        const expression = initializer && ts.isJsxExpression(initializer) ? initializer.expression : undefined;
        if (initializer && ts.isStringLiteral(initializer)) classes.add(initializer.text);
        if (expression) {
          const addLiteral = (part: ts.Node) => {
            if (ts.isStringLiteral(part) || ts.isNoSubstitutionTemplateLiteral(part)) classes.add(part.text);
            ts.forEachChild(part, addLiteral);
          };
          addLiteral(expression);
        }
        elements.set(tagName, classes);
      }
      ts.forEachChild(node, visit);
    };
    visit(node);
    const jsxElements = [...elements].sort(([left], [right]) => left.localeCompare(right))
      .map(([tagName, classValues]) => ({ tagName, classValues: [...classValues].sort() }));
    return [{
      sourceFile: relative(projectRoot, source.fileName).replaceAll('\\', '/'),
      exportName,
      props,
      imports,
      jsxElements,
      classValues: [...new Set(jsxElements.flatMap((element) => element.classValues))].sort(),
    }];
  });
});

const diagnostics = ts.getPreEmitDiagnostics(program)
  .filter((diagnostic) => !diagnostic.file || sourceFiles.includes(diagnostic.file))
  .map((diagnostic) => {
    const position = diagnostic.file && diagnostic.start !== undefined
      ? diagnostic.file.getLineAndCharacterOfPosition(diagnostic.start) : undefined;
    return {
      code: diagnostic.code,
      category: ts.DiagnosticCategory[diagnostic.category],
      message: ts.flattenDiagnosticMessageText(diagnostic.messageText, '\n'),
      sourceFile: diagnostic.file ? relative(projectRoot, diagnostic.file.fileName).replaceAll('\\', '/') : null,
      line: position ? position.line + 1 : null,
    };
  }).sort((left, right) => (left.sourceFile ?? '').localeCompare(right.sourceFile ?? '')
    || (left.line ?? 0) - (right.line ?? 0) || left.code - right.code || left.message.localeCompare(right.message));

process.stdout.write(`${JSON.stringify({ schemaVersion: 1, typescriptVersion: ts.version, tsconfig: basename(configPath), components, diagnostics })}\n`);
