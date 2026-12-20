import ts from 'typescript-eslint';
export default [
 {ignores:['dist/**','node_modules/**']},
 {files:['**/*.tsx'],languageOptions:{parser:ts.parser},plugins:{'@typescript-eslint':ts.plugin},rules:{
  'no-debugger':'error','no-duplicate-case':'error','no-dupe-keys':'error','no-unreachable':'error','no-constant-condition':'error','no-fallthrough':'error','no-self-assign':'error','no-unsafe-finally':'error','@typescript-eslint/no-unused-vars':['error',{argsIgnorePattern:'^_',varsIgnorePattern:'^React$'}]
 }}
]
