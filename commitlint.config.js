module.exports = {
  extends: ['@commitlint/config-conventional'],
  rules: {
    // 日本語の本文では、Misskey などの固有名詞の大文字を許可する
    'body-case': [0],
    // subject の PascalCase や固有名詞も許可する
    'subject-case': [0],
  },
};
