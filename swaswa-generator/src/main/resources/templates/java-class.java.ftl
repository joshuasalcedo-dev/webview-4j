<#-- Typed declaration and member sections; method bodies are small statement lists supplied by the consumer. -->
<#macro typeDecl value indent>
${indent}<#if value.documentation?has_content>/** ${value.documentation} */
${indent}</#if>${value.modifiers} <#if value.kind == "enum">enum<#elseif value.kind == "interface">interface<#else>class</#if> ${value.name}<#if value.extendsType?has_content> extends ${value.extendsType}</#if><#if value.implementsTypes?has_content> implements ${value.implementsTypes?join(", ")}</#if> {
<#if value.enumConstants?has_content>
${indent}    <#list value.enumConstants as constant>${constant.name}<#if constant.arguments?has_content>(<#list constant.arguments as arg>${arg}<#sep>, </#list>)</#if><#sep>,
${indent}    </#list>;
</#if>
<#list value.fields as field>
${indent}    ${field.modifiers} ${field.type} ${field.name}<#if field.initializer?has_content> = ${field.initializer}</#if>;
</#list>
<#list value.constructors as constructor>
${indent}    ${constructor.modifiers} ${constructor.name}(<#list constructor.parameters as parameter>${parameter.type} ${parameter.name}<#sep>, </#list>) {
<#list constructor.body as line>${indent}        ${line}
</#list>${indent}    }
</#list>
<#list value.methods as method>
<#list method.annotations as annotation>${indent}    @${annotation}
</#list><#if value.kind == "interface">${indent}    ${method.modifiers} ${method.returnType} ${method.name}(<#list method.parameters as parameter>${parameter.type} ${parameter.name}<#sep>, </#list>);
<#else>${indent}    ${method.modifiers} ${method.returnType} ${method.name}(<#list method.parameters as parameter>${parameter.type} ${parameter.name}<#sep>, </#list>) {
<#list method.body as line>${indent}        ${line}
</#list>${indent}    }
</#if>
</#list>
<#list value.nestedTypes as nested>
<@typeDecl value=nested indent=indent + "    "/>
</#list>${indent}}
</#macro>
<#if headerComment?has_content>${headerComment}
</#if>package ${packageName};
<#list imports as importName>import ${importName};
</#list>
<@typeDecl value=type indent=""/>
