<#macro renderStatement value>
<#if value.kind == "const">const ${value.name} = ${value.expression};
<#elseif value.kind == "let">let ${value.name} = ${value.expression};
<#elseif value.kind == "expression">${value.expression};
<#elseif value.kind == "return">return<#if value.expression?has_content> ${value.expression}</#if>;
<#elseif value.kind == "function">function ${value.name}(<#list value.parameters as parameter>${parameter}<#sep>, </#list>) {
<#list value.body as child>  <@renderStatement value=child/></#list>}
<#else><#stop "Unsupported JavaScript statement kind: " + value.kind></#if>
</#macro>
<#list statements as item><@renderStatement value=item/></#list>
