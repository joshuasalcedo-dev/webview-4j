<#list rules as rule>
${rule.selector} {
<#list rule.declarations as declaration>  ${declaration.property}: ${declaration.value};
</#list>}
</#list>
