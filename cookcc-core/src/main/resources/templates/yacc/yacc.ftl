<#if code?has_content && code.fileheader?has_content>
%{
${code.fileheader}
%}
</#if>
<#list tokenLines as line>
${line}
</#list>
<#list typeLines as line>
${line}
</#list>
<#if ignoreLine?has_content>
${ignoreLine}
</#if>
<#if captureLine?has_content>
${captureLine}
</#if>
<#if start?has_content>
%start ${start}
</#if>
%%
<#list grammars as grammar>
${grammar.rule}
<#list grammar.rhs as rhs>
	<#if rhs_index == 0>:<#else>|</#if><#if rhs.terms?has_content>	${rhs.terms}</#if><#if rhs.precedence?has_content> %prec ${rhs.precedence}</#if>
<#if rhs.action?has_content>
		{${rhs.action}}
</#if>
</#list>
	;

</#list>
%%
<#if code?has_content && code.default?has_content>
${code.default}
</#if>