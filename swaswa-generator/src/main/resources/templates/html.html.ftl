<#macro renderNode value>
<#if !value.tag?has_content>${value.text?html}<#else><${value.tag}<#list value.attributes?keys?sort as name> ${name}="${value.attributes[name]?html}"</#list>><#if value.children?has_content><#list value.children as child><@renderNode value=child/></#list></${value.tag}><#elseif value.tag?lower_case?matches("(area|base|br|col|embed|hr|img|input|link|meta|param|source|track|wbr)")><#-- HTML void elements have no closing tag. --><#else></${value.tag}></#if></#if>
</#macro>
<#if doctype?has_content><!${doctype}><#else><!DOCTYPE html></#if>
<html<#if language?has_content> lang="${language?html}"</#if>>
<head>
<meta charset="utf-8">
<title>${title?html}</title>
<#list head as child><@renderNode value=child/></#list></head>
<body><#list body as child><@renderNode value=child/></#list></body>
</html>
