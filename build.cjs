const fs = require('node:fs');
const path = require('node:path');

const modules = process.env.EQUIP_RENT_NODE_MODULES || path.join(__dirname, 'node_modules');
const webpack = require(path.join(modules, 'webpack'));
const babel = require(path.join(modules, '@babel/core'));
const jsx = require(path.join(modules, '@babel/plugin-transform-react-jsx'));
const output = path.join(__dirname, 'target/frontend');
const input = path.join(__dirname, 'target/App.js');

fs.mkdirSync(output, { recursive: true });
const source = fs.readFileSync(path.join(__dirname, 'frontend/App.jsx'), 'utf8');
const result = babel.transformSync(source, { plugins: [[jsx, { runtime: 'automatic' }]] });
fs.writeFileSync(input, result.code);
webpack({
    mode: 'production',
    entry: input,
    resolve: { modules: [modules] },
    output: { path: output, filename: 'app.js' }
}, (error, stats) => {
    if (error || stats.hasErrors()) {
        console.error(error || stats.toString({ all: false, errors: true }));
        process.exitCode = 1;
        return;
    }
    fs.writeFileSync(path.join(output, 'index.html'), `<!doctype html>
<html lang="ko">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>장비 대여</title>
    <script defer src="/app.js"></script>
</head>
<body><div id="root"></div></body>
</html>`);
});
