#!/usr/bin/env node
// Reusable TypeScript-aware Java facade generator. It has no Swaswa/runtime dependencies.
import { createRequire } from 'node:module';
import { createHash } from 'node:crypto';
import { readFileSync, mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';

const [typescriptEntry, componentSource, contractFile, modelOutput] = process.argv.slice(2);
if (![typescriptEntry, componentSource, contractFile, modelOutput].every(Boolean)) {
  throw new Error('usage: node ButtonModelBuilder.mjs <typescript-entry> <component.tsx> <contract.json> <model.json>');
}
const ts = createRequire(resolve(typescriptEntry))(resolve(typescriptEntry));
const contract = JSON.parse(readFileSync(contractFile, 'utf8'));
const source = ts.createSourceFile(componentSource, readFileSync(componentSource, 'utf8'), ts.ScriptTarget.Latest, true, ts.ScriptKind.TSX);
if (source.parseDiagnostics.length) throw new Error(`Cannot parse ${componentSource}: ${source.parseDiagnostics[0].messageText}`);

const unquote = (name) => name?.getText(source).replaceAll('"', '').replaceAll("'", '');
const property = (object, name) => object?.properties.find((item) =>
  (ts.isPropertyAssignment(item) || ts.isMethodDeclaration(item)) && unquote(item.name) === name);
const buttonImport = source.statements.find((item) => ts.isImportDeclaration(item) && item.moduleSpecifier.text === '@base-ui/react/button');
const buttonBinding = buttonImport?.importClause?.namedBindings;
if (!buttonBinding || !ts.isNamedImports(buttonBinding) || !buttonBinding.elements.some((e) => e.name.text === 'ButtonPrimitive' && e.propertyName?.text === 'Button')) {
  throw new Error('Button must import Button as ButtonPrimitive from @base-ui/react/button');
}
const declaration = source.statements.flatMap((statement) => ts.isVariableStatement(statement) ? [...statement.declarationList.declarations] : [])
  .find((item) => item.name.getText(source) === 'buttonVariants');
const cva = declaration?.initializer;
if (!cva || !ts.isCallExpression(cva) || !ts.isObjectLiteralExpression(cva.arguments[1])) {
  throw new Error('buttonVariants must use cva(baseClasses, { variants, defaultVariants })');
}
const options = cva.arguments[1];
const variantMaps = property(options, 'variants')?.initializer;
const defaults = property(options, 'defaultVariants')?.initializer;
if (!variantMaps || !ts.isObjectLiteralExpression(variantMaps) || !defaults || !ts.isObjectLiteralExpression(defaults)) {
  throw new Error('Button variants and defaults must be literal object definitions');
}
const choices = (key) => {
  const map = property(variantMaps, key)?.initializer;
  if (!map || !ts.isObjectLiteralExpression(map)) throw new Error(`Missing ${key} variant map`);
  return map.properties.map((item) => unquote(item.name)).filter(Boolean);
};
const variants = choices('variant');
const sizes = choices('size');
const defaultValue = (key) => property(defaults, key)?.initializer?.text;
if (JSON.stringify(variants) !== JSON.stringify(contract.variants) || JSON.stringify(sizes) !== JSON.stringify(contract.sizes)) {
  throw new Error(`Button variant contract changed (variants=${JSON.stringify(variants)}, sizes=${JSON.stringify(sizes)}); update ${contractFile} before regenerating`);
}
if (defaultValue('variant') !== contract.defaultVariant || defaultValue('size') !== contract.defaultSize) {
  throw new Error('Button defaults changed; update the typed contract before regenerating');
}
const button = source.statements.find((node) => ts.isFunctionDeclaration(node) && node.name?.text === 'Button');
const buttonPropsType = button?.parameters[0]?.type?.getText(source) ?? '';
if (!buttonPropsType.includes('ButtonPrimitive.Props') || !buttonPropsType.includes('VariantProps<typeof buttonVariants>')) {
  throw new Error('Button props must remain ButtonPrimitive.Props & VariantProps<typeof buttonVariants>');
}
const rendersPrimitive = (node) => {
  if ((ts.isJsxOpeningElement(node) || ts.isJsxSelfClosingElement(node)) && node.tagName.getText(source) === 'ButtonPrimitive') return true;
  let found = false;
  ts.forEachChild(node, (child) => { if (rendersPrimitive(child)) found = true; });
  return found;
};
if (!button || !rendersPrimitive(button)) throw new Error('Button must render the canonical ButtonPrimitive');

// Resolve ButtonPrimitive.Props with TypeScript so inherited prop changes cannot silently stale the Java API.
const configPath = resolve(dirname(componentSource), '../../../tsconfig.app.json');
const tsconfig = ts.readConfigFile(configPath, ts.sys.readFile);
if (tsconfig.error) throw new Error(`Cannot read ${configPath}: ${ts.flattenDiagnosticMessageText(tsconfig.error.messageText, '\n')}`);
const parsedConfig = ts.parseJsonConfigFileContent(tsconfig.config, ts.sys, dirname(configPath));
const program = ts.createProgram(parsedConfig.fileNames, parsedConfig.options);
const checker = program.getTypeChecker();
const sourceFile = program.getSourceFile(resolve(componentSource));
const typedButton = sourceFile?.statements.find((node) => ts.isFunctionDeclaration(node) && node.name?.text === 'Button');
const propsType = typedButton?.parameters[0] && checker.getTypeAtLocation(typedButton.parameters[0]);
const props = propsType?.getProperties() ?? [];
const propSignature = [...props].sort((a, b) => a.getName().localeCompare(b.getName()))
  .map((prop) => `${prop.getName()}: ${checker.typeToString(checker.getTypeOfSymbolAtLocation(prop, typedButton.parameters[0]))}`).join('\n');
const propHash = createHash('sha256').update(propSignature).digest('hex');
if (contract.propContractHash !== propHash) throw new Error(`Button prop contract changed (${propHash}); review its Java mappings and update ${contractFile}`);
const propNames = new Set(props.map((prop) => prop.getName()));
const missingProps = contract.props.filter((name) => !propNames.has(name));
if (missingProps.length) throw new Error(`Button contract is missing source props: ${missingProps.join(', ')}`);
const typeProp = propsType?.getProperty('type');
const type = typeProp && checker.getNonNullableType(checker.getTypeOfSymbolAtLocation(typeProp, typedButton.parameters[0]));
const types = type?.isUnion() ? type.types.map((member) => member.value).filter((value) => typeof value === 'string') : [];
if (JSON.stringify(types) !== JSON.stringify(contract.types)) throw new Error(`Button type values changed: ${JSON.stringify(types)}`);

const textProperties = [
  ['Name','name','name'], ['Value','value','value'], ['Form','form','form'], ['FormAction','formAction','formAction'], ['FormEncType','formEncType','formEncType'],
  ['FormMethod','formMethod','formMethod'], ['FormTarget','formTarget','formTarget'], ['Id','id','id'], ['Title','title','title'],
  ['AccessKey','accessKey','accessKey'], ['Dir','dir','dir'], ['Lang','lang','lang'], ['Role','role','role'], ['Slot','slot','slot'], ['Part','part','part'],
  ['Popover','popover','popover'], ['PopoverTarget','popoverTarget','popoverTarget'], ['PopoverTargetAction','popoverTargetAction','popoverTargetAction'],
  ['AriaLabel','aria-label','ariaLabel'], ['AriaLabelledBy','aria-labelledby','ariaLabelledBy'], ['AriaDescribedBy','aria-describedby','ariaDescribedBy'], ['AriaDescription','aria-description','ariaDescription'],
  ['AriaCurrent','aria-current','ariaCurrent'], ['AriaHasPopup','aria-haspopup','ariaHasPopup'], ['AriaControls','aria-controls','ariaControls'], ['AriaLive','aria-live','ariaLive'], ['AriaPressed','aria-pressed','ariaPressed'],
];
const boolProperties = [['Disabled','disabled'], ['FocusableWhenDisabled','focusableWhenDisabled'], ['NativeButton','nativeButton'], ['AutoFocus','autoFocus'], ['FormNoValidate','formNoValidate'], ['Hidden','hidden'], ['Inert','inert']];
const constant = (word) => word.toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '');
const params = (...values) => values.map(([type, name]) => ({ type, name }));
const method = (name, returnType, parameters = [], body = [], modifiers = 'public', annotations = []) => ({ modifiers, returnType, name, parameters, annotations, body });
const field = (name, type, initializer = null, modifiers = 'private') => ({ modifiers, type, name, initializer });
const enumType = (name, values) => ({
  kind: 'enum', modifiers: 'public', name, documentation: null, extendsType: null, implementsTypes: ['HtmlLiteral'],
  enumConstants: values.map((value) => ({ name: constant(value), arguments: [`"${value}"`] })),
  fields: [field('literal', 'String', null, 'private final')],
  constructors: [{ modifiers: '', name, parameters: params(['String','literal']), body: ['this.literal = literal;'] }],
  methods: [method('literal', 'String', [], ['return literal;'], 'public', ['Override'])], nestedTypes: [],
});
const styleType = {
  kind: 'class', modifiers: 'public static final', name: 'SwaButtonStyle',
  documentation: 'A live view of ReactElement inline styles with composable component CSS.', extendsType: null, implementsTypes: ['CssFile'], enumConstants: [],
  fields: [field('model','Style',null,'private final'), field('owner','SwaButton',null,'private final')],
  constructors: [{ modifiers: 'private', name: 'SwaButtonStyle', parameters: params(['Style','model'],['SwaButton','owner']), body: ['this.model = model;','this.owner = owner;'] }],
  methods: [
    method('defaultPreset','SwaButtonStyle',[],['return new SwaButtonStyle(Style.of(), null);'],'public static'),
    method('with','SwaButtonStyle',params(['CssProperty','property'],['CssToken','token']),['Objects.requireNonNull(property, "property");','Objects.requireNonNull(token, "token");','model.set(token.name(), token.value());','model.set(property, Style.var(token.name()));','return this;']),
    method('token','SwaButtonStyle',params(['CssToken','token']),['Objects.requireNonNull(token, "token");','model.set(token.name(), token.value());','return this;']),
    method('tokens','CssTokens',[],['CssTokens result = CssTokens.empty();','for (var entry : model.declarations().entrySet()) if (entry.getKey().startsWith("--")) result = result.with(entry.getKey(), entry.getValue());','return result;']),
    method('utility','SwaButtonStyle',params(['Utility','utility']),['if (owner == null) throw new IllegalStateException("typed utilities must be added through button.style() so they update its class model");','owner.cssClass(Objects.requireNonNull(utility, "utility"));','return this;']),
    method('values','Style',[],['return Style.of().add(model);']),
    method('name','String',[],['return "swa-button.style.css";'],'public',['Override']),
    method('source','String',[],['return model.isEmpty() ? "" : "[data-slot=\\\"button\\\"] { " + model.toCss() + " }";'],'public',['Override']),
    method('compose','CssFile',params(['CssFile...','additions']),['CssFile[] files = new CssFile[additions.length + 1];','files[0] = this;','System.arraycopy(additions, 0, files, 1, additions.length);','return CssFile.compose("swa-button.custom.css", files);']),
  ], nestedTypes: [],
};
const methods = [
  method('label','String',[],['return getText();']),
  method('label','SwaButton',params(['String','value']),['setText(value);','return this;']),
  method('setVariant','SwaButton',params(['Variant','value']),['this.variant = Objects.requireNonNull(value, "variant");','return prop("variant", this.variant);']),
  method('getVariant','Variant',[],['return variant;']), method('variant','Variant',[],['return getVariant();']), method('variant','SwaButton',params(['Variant','value']),['return setVariant(value);']),
  method('setSize','SwaButton',params(['Size','value']),['this.size = Objects.requireNonNull(value, "size");','return prop("size", this.size);']),
  method('getSize','Size',[],['return size;']), method('size','Size',[],['return getSize();']), method('size','SwaButton',params(['Size','value']),['return setSize(value);']),
  method('setType','SwaButton',params(['Type','value']),['this.type = Objects.requireNonNull(value, "type");','return prop("type", this.type);']),
  method('getType','Type',[],['return type;']), method('type','Type',[],['return getType();']), method('type','SwaButton',params(['Type','value']),['return setType(value);']),
];
for (const [beanName, propertyName] of boolProperties) {
  const accessor = propertyName;
  methods.push(method(`set${beanName}`,'SwaButton',params(['boolean','value']),[`return prop("${propertyName}", value);`]));
  methods.push(method(`is${beanName}`,'boolean',[],[`return Boolean.TRUE.equals(getProp("${propertyName}", Boolean.class));`]));
  methods.push(method(accessor,'boolean',[],[`return is${beanName}();`]));
  methods.push(method(accessor,'SwaButton',params(['boolean','value']),[`return set${beanName}(value);`]));
}
methods.push(method('setTabIndex','SwaButton',params(['int','value']),['return prop("tabIndex", value);']));
methods.push(method('getTabIndex','Integer',[],['return getProp("tabIndex", Integer.class);']));
methods.push(method('tabIndex','Integer',[],['return getTabIndex();']));
methods.push(method('tabIndex','SwaButton',params(['int','value']),['return setTabIndex(value);']));
for (const [beanName, propertyName, accessor] of textProperties) {
  methods.push(method(`set${beanName}`,'SwaButton',params(['String','value']),[`return prop("${propertyName}", value);`]));
  methods.push(method(`get${beanName}`,'String',[],[`return getProp("${propertyName}", String.class);`]));
  methods.push(method(accessor,'String',[],[`return get${beanName}();`]));
  methods.push(method(accessor,'SwaButton',params(['String','value']),[`return set${beanName}(value);`]));
}
methods.push(
  method('onFocus','SwaButton',params(['ReactListener','listener']),['return onEvent("onFocus", listener);']),
  method('onBlur','SwaButton',params(['ReactListener','listener']),['return onEvent("onBlur", listener);']),
  method('onClick','SwaButton',params(['ReactListener','listener']),['return onEvent("onClick", listener);']),
  method('onClick','SwaButton',params(['Runnable','action']),['Objects.requireNonNull(action, "action");','return onClick(event -> action.run());']),
  method('onKeyDown','SwaButton',params(['ReactListener','listener']),['return onEvent("onKeyDown", listener);']),
  method('onKeyUp','SwaButton',params(['ReactListener','listener']),['return onEvent("onKeyUp", listener);']),
  method('style','SwaButtonStyle',[],['return new SwaButtonStyle(getStyle(), this);']),
  method('style','SwaButton',params(['SwaButtonStyle','value']),['Objects.requireNonNull(value, "style");','Style snapshot = value.values();','getStyle().clear().add(snapshot);','return this;']),
  method('libraries','List<PageScript>',[],['return List.of(PageScript.resource("react:swa-button", SwaButton.class, "swa-button.js"));'],'protected',['Override']),
);
const generatedModel = {
  headerComment: '// Generated by swaswa-ui Button build integration from the canonical shadcn Button contract.',
  packageName: contract.packageName,
  imports: ['io.joshuasalcedo.swaswa.css.CssProperty','io.joshuasalcedo.swaswa.css.Style','io.joshuasalcedo.swaswa.css.foundation.CssFile','io.joshuasalcedo.swaswa.css.foundation.CssToken','io.joshuasalcedo.swaswa.css.foundation.CssTokens','io.joshuasalcedo.swaswa.html.HtmlLiteral','io.joshuasalcedo.swaswa.html.Node','io.joshuasalcedo.swaswa.html.PageScript','io.joshuasalcedo.swaswa.react.ReactElement','io.joshuasalcedo.swaswa.react.ReactListener','io.joshuasalcedo.swaswa.tailwind.Utility','java.util.List','java.util.Objects'],
  type: {
    kind: 'class', modifiers: 'public', name: 'SwaButton', documentation: 'Typed Java facade over the canonical shadcn/ui Button React component.',
    extendsType: 'ReactElement<SwaButton>', implementsTypes: [], enumConstants: [],
    fields: [field('variant','Variant',`Variant.${constant(contract.defaultVariant)}`),field('size','Size',`Size.${constant(contract.defaultSize)}`),field('type','Type','Type.BUTTON')],
    constructors: [
      { modifiers: 'public', name: 'SwaButton', parameters: [], body: ['super("Button", true);','style(SwaButtonStyle.defaultPreset());','variant(variant);','size(size);','type(type);'] },
      { modifiers: 'public', name: 'SwaButton', parameters: params(['String','label']), body: ['this();','label(label);'] },
      { modifiers: 'public', name: 'SwaButton', parameters: params(['Node...','children']), body: ['this();','for (Node child : children) add(child);'] },
    ],
    methods, nestedTypes: [enumType('Variant',variants),enumType('Size',sizes),enumType('Type',types),styleType],
  },
};
const buttonModel = {
  headerComment: '// Generated by swaswa-ui package-family build mapping; retains the SwaButton compatibility API.',
  packageName: 'io.joshuasalcedo.swaswa.ui.button',
  imports: [],
  type: {
    kind: 'class', modifiers: 'public final', name: 'Button', documentation: 'Package-family Button entry point; existing SwaButton remains source-compatible.',
    extendsType: 'SwaButton', implementsTypes: [], enumConstants: [], fields: [],
    constructors: [
      { modifiers: 'public', name: 'Button', parameters: [], body: ['super();'] },
      { modifiers: 'public', name: 'Button', parameters: params(['String','label']), body: ['super(label);'] },
    ], methods: [], nestedTypes: [],
  },
};
const cardModel = {
  headerComment: '// Generated by swaswa-ui component-field fixture using the shared Java source plan.',
  packageName: 'io.joshuasalcedo.swaswa.ui.card',
  imports: ['io.joshuasalcedo.swaswa.html.HtmlElement', 'io.joshuasalcedo.swaswa.ui.button.Button', 'java.util.Objects'],
  type: {
    kind: 'class', modifiers: 'public', name: 'Card', documentation: 'A simple card container composed with a typed Button child.',
    extendsType: 'HtmlElement<Card>', implementsTypes: [], enumConstants: [],
    fields: [field('button','Button','new Button()')],
    constructors: [
      { modifiers: 'public', name: 'Card', parameters: [], body: ['super("div", false);','setButton(button);'] },
      { modifiers: 'public', name: 'Card', parameters: params(['Button','button']), body: ['this();','setButton(button);'] },
    ],
    methods: [
      method('getButton','Button',[],['return button;']),
      method('setButton','Card',params(['Button','value']),['Objects.requireNonNull(value, "button");','remove(button);','button = value;','add(button);','return this;']),
      method('button','Button',[],['return getButton();']),
      method('button','Card',params(['Button','value']),['return setButton(value);']),
    ], nestedTypes: [],
  },
};
const units = [
    { source: generatedModel, dependencies: [] },
    { source: buttonModel, dependencies: [`${contract.packageName}.SwaButton`] },
    { source: cardModel, dependencies: ['io.joshuasalcedo.swaswa.ui.button.Button'] },
  ];
const migrationSelection = process.env.SWASWA_MIGRATION_COMPONENTS ?? process.env.SWASWA_MIGRATION_COMPONENT;
const selectedComponents = migrationSelection ? new Set(migrationSelection.split(',').map((value) => value.trim()).filter(Boolean)) : null;
// The standard UI artifact owns only Shadcn UI primitives. The Card composition
// sample is opt-in because Card's HtmlElement composition belongs to the next
// integration slice and must not pull `swaswa-component`/`swaswa-html` upward.
let selectedUnits = units.slice(0, 2);
if (selectedComponents) {
  selectedUnits = [];
  if (selectedComponents.has('button')) selectedUnits.push(...units.slice(0, 2));
  if (selectedComponents.has('card-composition')) {
    if (!selectedComponents.has('button')) selectedUnits.push(...units.slice(0, 2));
    selectedUnits.push(units[2]);
  }
}
const generatedPlan = { units: selectedUnits };
const modelPath = resolve(modelOutput);
mkdirSync(dirname(modelPath), { recursive: true });
writeFileSync(modelPath, `${JSON.stringify(generatedPlan, null, 2)}\n`, 'utf8');
console.log(`ButtonModelBuilder: validated Button contract and emitted a generic JavaSourcePlan ${modelPath}`);
