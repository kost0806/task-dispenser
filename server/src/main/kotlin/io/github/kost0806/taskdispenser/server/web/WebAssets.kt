package io.github.kost0806.taskdispenser.server.web

/** 웹 화면 CSS/JS. 외부 리소스 없이 인라인으로만 쓴다(집 서버·Funnel 환경에서 단순하게). */
internal object WebAssets {
    val CSS = """
        :root {
          --bg: #f6f7fb; --fg: #1b1d23; --muted: #626775; --card: #ffffff; --line: #e3e5ec;
          --primary: #3d5afe; --primary-fg: #ffffff; --soft: #eef1ff;
          --p1: #9aa0ad; --p2: #4c9a6a; --p3: #3d5afe; --p4: #f08c00; --p5: #e03131;
        }
        @media (prefers-color-scheme: dark) {
          :root {
            --bg: #121318; --fg: #e8e9ee; --muted: #9a9fad; --card: #1c1e25; --line: #2c2f39;
            --primary: #8c9eff; --primary-fg: #10131f; --soft: #232842;
            --p1: #7d8391; --p2: #69c08c; --p3: #8c9eff; --p4: #ffa94d; --p5: #ff6b6b;
          }
        }
        * { box-sizing: border-box; }
        body { margin: 0; background: var(--bg); color: var(--fg);
               font: 16px/1.5 -apple-system, BlinkMacSystemFont, "Apple SD Gothic Neo", "Noto Sans KR", "Malgun Gothic", sans-serif; }
        a { color: var(--primary); }
        .top { position: sticky; top: 0; background: var(--card); border-bottom: 1px solid var(--line); z-index: 1; }
        .top nav { max-width: 640px; margin: 0 auto; display: flex; gap: 4px; padding: 8px 12px; overflow-x: auto; }
        .top nav a { padding: 6px 12px; border-radius: 999px; text-decoration: none; color: var(--fg); white-space: nowrap; }
        .top nav a.on { background: var(--soft); color: var(--primary); font-weight: 600; }
        .wrap { max-width: 640px; margin: 0 auto; padding: 16px; }
        h1 { font-size: 22px; margin: 8px 0 16px; }
        h2 { font-size: 15px; color: var(--muted); margin: 28px 0 8px; font-weight: 600; }
        .card { background: var(--card); border: 1px solid var(--line); border-radius: 16px; padding: 20px; }
        .now { border: 2px solid var(--primary); }
        .now .title { font-size: 26px; font-weight: 700; margin: 4px 0 8px; word-break: keep-all; }
        .meta { color: var(--muted); font-size: 14px; }
        .why { color: var(--muted); font-size: 13px; margin-top: 8px; }
        .tag { display: inline-block; font-size: 13px; font-weight: 600; }
        .lv1 { color: var(--p1); } .lv2 { color: var(--p2); } .lv3 { color: var(--p3); } .lv4 { color: var(--p4); } .lv5 { color: var(--p5); }
        .actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 16px; align-items: center; }
        form.inline { display: inline; margin: 0; }
        button, .btn { font: inherit; border-radius: 10px; border: 1px solid var(--line); background: var(--card); color: var(--fg);
                       padding: 8px 14px; cursor: pointer; text-decoration: none; display: inline-block; }
        button.primary, .btn.primary { background: var(--primary); color: var(--primary-fg); border-color: var(--primary); font-weight: 600; }
        button.link { border: none; background: none; color: var(--muted); padding: 8px 4px; text-decoration: underline; }
        button.danger { color: var(--p5); }
        .notice { background: var(--soft); border-radius: 10px; padding: 10px 14px; margin-bottom: 16px; }
        .error { background: #ffe3e3; color: #a51111; border-radius: 10px; padding: 10px 14px; margin-bottom: 16px; }
        ul.items { list-style: none; padding: 0; margin: 0; }
        ul.items li { background: var(--card); border: 1px solid var(--line); border-radius: 12px; padding: 12px 14px; margin-bottom: 8px;
                      display: flex; gap: 12px; align-items: center; }
        ul.items li .body { flex: 1; min-width: 0; }
        ul.items li .name { font-weight: 600; text-decoration: none; color: var(--fg); }
        ul.items li.finished .name { text-decoration: line-through; color: var(--muted); }
        .score { font-size: 13px; color: var(--muted); white-space: nowrap; }
        .field { margin-bottom: 18px; }
        .field > label, .field > .label { display: block; font-weight: 600; margin-bottom: 6px; }
        .hint { color: var(--muted); font-size: 13px; margin-top: 4px; }
        input[type=text], input[type=password], input[type=number], input[type=datetime-local], textarea {
          width: 100%; font: inherit; padding: 10px 12px; border-radius: 10px; border: 1px solid var(--line); background: var(--card); color: var(--fg); }
        textarea { min-height: 80px; }
        .row { display: flex; gap: 8px; } .row > * { flex: 1; }
        .choice { display: flex; gap: 8px; flex-wrap: wrap; }
        .choice label { border: 1px solid var(--line); border-radius: 999px; padding: 6px 14px; cursor: pointer; font-weight: 500; }
        .choice input { margin-right: 6px; }
        /* 우선순위 슬라이더 */
        .prio-value { font-size: 20px; font-weight: 700; margin-left: 6px; }
        input[type=range] { width: 100%; height: 32px; accent-color: var(--p3); }
        .ticks { display: flex; justify-content: space-between; gap: 4px; }
        .ticks button { flex: 1; padding: 6px 0; font-size: 13px; border-radius: 8px; }
        .ticks button.on { background: var(--soft); font-weight: 700; }
        .tabs { display: flex; gap: 6px; margin-bottom: 12px; }
        .tabs a { padding: 6px 12px; border-radius: 999px; border: 1px solid var(--line); text-decoration: none; color: var(--fg); }
        .tabs a.on { background: var(--primary); border-color: var(--primary); color: var(--primary-fg); }
        .capture { display: flex; gap: 8px; margin-top: 16px; } .capture input { flex: 1; }
        code { background: var(--soft); padding: 1px 5px; border-radius: 5px; font-size: 14px; }
        .login { max-width: 380px; margin: 48px auto; }
    """.trimIndent()

    /** 슬라이더 값이 바뀌면 라벨·색·눈금 버튼을 갱신. 눈금 버튼을 누르면 그 값으로 설정. */
    val PRIORITY_JS = """
        const TD_LABELS = {1:'언젠가', 2:'낮음', 3:'보통', 4:'높음', 5:'최우선'};
        const TD_COLORS = {1:'var(--p1)', 2:'var(--p2)', 3:'var(--p3)', 4:'var(--p4)', 5:'var(--p5)'};
        function tdPrio(v, set) {
          v = String(v);
          const range = document.getElementById('priority');
          if (set) range.value = v;
          range.style.accentColor = TD_COLORS[v];
          range.setAttribute('aria-valuetext', TD_LABELS[v]);
          const out = document.getElementById('priority-label');
          out.textContent = TD_LABELS[v] + ' (' + v + ')';
          out.className = 'prio-value lv' + v;
          document.querySelectorAll('.ticks button').forEach(b => b.classList.toggle('on', b.dataset.level === v));
        }
        document.addEventListener('DOMContentLoaded', () => { const r = document.getElementById('priority'); if (r) tdPrio(r.value); });
    """.trimIndent()
}
