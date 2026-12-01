// 한 페이지 스토리북: Storybook 과 같은 스토리 파일(src/stories)을 그대로 읽어 한 페이지에 모두 그린다.
// 아티팩트처럼 iframe·주소 이동을 쓰기 어려운 곳에서 리뷰·댓글용으로 쓴다.
import '../src/styles/tokens.css';
import '../src/styles/base.css';
import '../src/styles/components.css';
import '../src/styles/gacha.css';
import '../src/styles/storybook.css';
import './showcase.css';
import { enhance, icon, esc } from '../src/components/index.js';
import introMdx from '../src/docs/Introduction.mdx?raw';

const modules = import.meta.glob('../src/stories/*.stories.js', { eager: true });
const sources = import.meta.glob('../src/stories/*.stories.js', { eager: true, query: '?raw', import: 'default' });

// 리뷰 순서: 새 시안(B 가챠) → 이전 시안(A 번호표) → 공통
const SECTIONS = [
  { name: '시안 B · 가챠', concept: 'gacha', groups: [
    { title: '시안 B · 가챠/화면', slug: 'b-screens', screens: true },
    { title: '시안 B · 가챠/뽑기 기계', slug: 'b-machine' },
    { title: '시안 B · 가챠/뽑은 캡슐', slug: 'b-draw' },
    { title: '시안 B · 가챠/캡슐과 우선순위', slug: 'b-capsule' },
    { title: '시안 B · 가챠/목록', slug: 'b-lists' },
  ] },
  { name: '시안 A · 번호표', concept: 'ticket', groups: [
    { title: '시안 A · 번호표/화면', slug: 'a-screens', screens: true },
    { title: '시안 A · 번호표/번호표', slug: 'a-ticket' },
    { title: '시안 A · 번호표/우선순위', slug: 'a-priority' },
    { title: '시안 A · 번호표/목록', slug: 'a-lists' },
  ] },
  { name: '공통', concept: 'ticket', groups: [
    { title: '공통/파운데이션', slug: 'foundations' },
    { title: '공통/버튼', slug: 'buttons' },
    { title: '공통/입력', slug: 'fields' },
    { title: '공통/뼈대와 안내', slug: 'shell' },
  ] },
];
const GROUPS = SECTIONS.flatMap((sec) => sec.groups.map((g) => ({ ...g, section: sec.name, concept: sec.concept })));

const QUESTIONS = [
  { id: 'q-palette', text: '캡슐 색은 가챠 등급색(일반 회색 → 전설 금색)과 온도색(회색 → 진홍) 중 어느 쪽이 좋을까요? "캡슐 색 후보 비교"에서 나란히 볼 수 있어요.' },
  { id: 'q-reroll', text: '다시 뽑기는 한 번 뽑을 때 2번까지로 해 뒀어요. 횟수를 바꾸거나 없앨까요? 무제한이면 쉬운 것만 골라 뽑게 될 수 있어요.' },
  { id: 'q-odds', text: '뽑은 캡슐에 후보와 확률, 점수를 그대로 보여줘요. 재미있고 투명하지만 숫자가 많아요. 줄일까요?' },
  { id: 'q-capture', text: '넣기 입구를 하나로 줄일까요? 지금은 떠 있는 "캡슐 넣기" 버튼과 화면 안 "한 줄로 넣기" 칸이 둘 다 있어요.' },
];

const kebab = (s) => s.replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase();

function loadGroups() {
  const byTitle = {};
  for (const [path, mod] of Object.entries(modules)) {
    const meta = mod.default;
    const order = [...sources[path].matchAll(/^export const (\w+)/gm)].map((m) => m[1]).filter((n) => n in mod);
    byTitle[meta.title] = { meta, stories: order.map((name) => ({ exportName: name, ...mod[name] })) };
  }
  return GROUPS.filter((g) => byTitle[g.title]).map((g) => ({ ...g, ...byTitle[g.title] }));
}

/** 한 페이지에 같은 컴포넌트가 여러 번 나오므로 id 를 스토리마다 고유하게 바꾼다. */
function uniquifyIds(root, prefix) {
  const map = {};
  root.querySelectorAll('[id]').forEach((el) => {
    map[el.id] = `${prefix}--${el.id}`;
    el.id = map[el.id];
  });
  const remap = (v) => v.split(/\s+/).map((x) => map[x] ?? x).join(' ');
  root.querySelectorAll('[for],[aria-labelledby],[aria-describedby],[data-td-target],[data-td-clear]').forEach((el) => {
    for (const attr of ['for', 'aria-labelledby', 'aria-describedby', 'data-td-target', 'data-td-clear']) {
      if (el.hasAttribute(attr)) el.setAttribute(attr, remap(el.getAttribute(attr)));
    }
  });
}

function renderStory(meta, story, id) {
  const canvas = document.createElement('div');
  const layout = story.parameters?.layout ?? meta.parameters?.layout ?? 'padded';
  canvas.className = `sb-canvas sb-canvas--${layout}`;
  const args = { ...(meta.args ?? {}), ...(story.args ?? {}) };
  const render = story.render ?? meta.render;
  try {
    const out = render(args, { args, globals: {} });
    if (typeof out === 'string') canvas.innerHTML = out;
    else canvas.append(out);
    uniquifyIds(canvas, id);
    if (typeof out === 'string') enhance(canvas);
  } catch (e) {
    canvas.textContent = `이 스토리를 그리지 못했어요: ${e.message}`;
  }
  return canvas;
}

/** Introduction.mdx 를 간단한 마크다운 규칙으로 HTML 로 바꾼다(제목·목록·굵게·코드). */
function mdToHtml(md) {
  const inline = (s) => esc(s).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>').replace(/`([^`]+)`/g, '<code>$1</code>');
  const out = [];
  let list = null;
  const closeList = () => { if (list) { out.push(`</${list}>`); list = null; } };
  for (const raw of md.split('\n')) {
    const line = raw.trimEnd();
    if (line.startsWith('import ') || line.startsWith('<Meta')) continue;
    let m;
    if ((m = line.match(/^# (.+)/))) { closeList(); continue; } // 페이지 제목과 겹쳐서 생략
    if ((m = line.match(/^## (.+)/))) { closeList(); out.push(`<h3>${inline(m[1])}</h3>`); continue; }
    if ((m = line.match(/^\d+\. (.+)/))) { if (list !== 'ol') { closeList(); out.push('<ol>'); list = 'ol'; } out.push(`<li>${inline(m[1])}</li>`); continue; }
    if ((m = line.match(/^- (.+)/))) { if (list !== 'ul') { closeList(); out.push('<ul>'); list = 'ul'; } out.push(`<li>${inline(m[1])}</li>`); continue; }
    if (!line) { closeList(); continue; }
    closeList();
    out.push(`<p>${inline(line)}</p>`);
  }
  closeList();
  return out.join('\n');
}

function commentButton(targetId, label = '의견 남기기') {
  return `<button class="sb-comment" type="button" data-comment-for="${esc(targetId)}" hidden>${icon('edit')}<span>${esc(label)}</span></button>`;
}

function build() {
  const groups = loadGroups();
  const app = document.getElementById('app');
  const storyCount = groups.reduce((n, g) => n + g.stories.length, 0);

  app.innerHTML = `
  <header class="sb-top">
    <div class="sb-top__inner">
      <a class="sb-brand" href="#intro">${icon('ticket')}<span>지금 뭐해? 스토리북</span></a>
      <div class="sb-theme" role="group" aria-label="테마">
        <button type="button" data-theme-set="system">시스템</button>
        <button type="button" data-theme-set="light">라이트</button>
        <button type="button" data-theme-set="dark">다크</button>
      </div>
    </div>
  </header>
  <div class="sb-layout">
    <nav class="sb-nav" aria-label="스토리 목록">
      <a href="#intro">소개</a>
      ${SECTIONS.map((sec) => `<p class="sb-nav__section">${esc(sec.name)}</p>${groups
        .filter((g) => g.section === sec.name)
        .map((g) => `<a href="#${g.slug}">${esc(g.title.split('/')[1])}<span>${g.stories.length}</span></a>`)
        .join('')}`).join('')}
    </nav>
    <main class="sb-main" id="sb-main"></main>
  </div>`;

  const main = app.querySelector('#sb-main');

  const intro = document.createElement('section');
  intro.className = 'sb-intro';
  intro.id = 'intro';
  intro.innerHTML = `
    <p class="sb-eyebrow">디자인 시스템 v0.1 · 스토리 ${storyCount}개</p>
    <h1>지금 뭐해? 스토리북</h1>
    <p class="sb-lede">앱과 웹 화면을 만들기 전에 디자인을 확정하려고 만든 페이지예요. 새 시안 B는 가챠예요. 점수가 비슷한 할 일 중 하나가 캡슐로 나오고, 캡슐 색과 별이 중요도예요. 이전 시안 A(번호표)는 비교용으로 남겨 뒀어요. 고칠 곳이 보이면 그 자리에 의견을 남겨 주세요.</p>
    <p class="sb-lede"><a href="#b-machine">뽑기 체험</a>에서 손잡이를 돌려 실제 규칙대로 뽑아 볼 수 있어요.</p>
    <section class="sb-questions" aria-labelledby="sb-q-title">
      <h2 id="sb-q-title">먼저 정해 주실 것</h2>
      <ol>${QUESTIONS.map((q) => `<li id="${q.id}" data-comment-target><p>${esc(q.text)}</p>${commentButton(q.id, '답 남기기')}</li>`).join('')}</ol>
    </section>
    <details class="sb-principles"><summary>디자인 원칙 읽기</summary><div class="sb-prose">${mdToHtml(introMdx)}</div></details>`;
  main.append(intro);

  for (const g of groups) {
    const section = document.createElement('section');
    section.className = `sb-group sb-group--${g.slug}`;
    section.id = g.slug;
    const desc = g.meta.parameters?.docs?.description?.component;
    section.innerHTML = `<header class="sb-group__head"><p class="sb-eyebrow">${esc(g.section)}</p><h2>${esc(g.title.split('/')[1])}</h2>${desc ? `<p class="sb-group__desc">${esc(desc)}</p>` : ''}</header><div class="sb-stories"></div>`;
    const list = section.querySelector('.sb-stories');
    for (const story of g.stories) {
      const id = `${g.slug}-${kebab(story.exportName)}`;
      const card = document.createElement('article');
      card.className = 'sb-story';
      if (g.screens) card.classList.add(story.parameters?.layout === 'fullscreen' ? 'sb-story--wide' : 'sb-story--phone');
      card.id = id;
      card.setAttribute('data-comment-target', '');
      card.innerHTML = `<header class="sb-story__head"><h3>${esc(story.name ?? story.exportName)}</h3><a class="sb-story__link" href="#${id}" aria-label="이 스토리 주소">#</a>${commentButton(id)}</header>`;
      const canvas = renderStory(g.meta, story, id);
      if (g.concept === 'gacha') canvas.classList.add('td-gacha');
      card.append(canvas);
      list.append(card);
    }
    main.append(section);
  }
}

// ------------------------------------------------------------------ 테마
function setupTheme() {
  const root = document.documentElement;
  const read = () => { try { return localStorage.getItem('sb-theme'); } catch { return null; } };
  const save = (v) => { try { localStorage.setItem('sb-theme', v); } catch { /* 저장 못 해도 동작에는 지장 없음 */ } };
  const apply = (v) => {
    if (v === 'light' || v === 'dark') root.dataset.theme = v;
    else delete root.dataset.theme;
    document.querySelectorAll('[data-theme-set]').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.themeSet === v)));
  };
  apply(read() ?? root.dataset.theme ?? 'system');
  document.querySelectorAll('[data-theme-set]').forEach((b) =>
    b.addEventListener('click', () => {
      apply(b.dataset.themeSet);
      save(b.dataset.themeSet);
    }),
  );
}

// ------------------------------------------------------------------ 의견(댓글)
async function setupComments() {
  const comments = await window.claude?.use?.('comments').catch(() => null);
  if (!comments) return; // 이 화면에서는 페이지 버튼 대신 앱의 댓글 기능을 쓰면 된다
  document.querySelectorAll('[data-comment-for]').forEach((btn) => {
    btn.hidden = false;
    btn.addEventListener('click', async () => {
      const target = document.getElementById(btn.dataset.commentFor);
      if (!target) return;
      try {
        await comments.openComposer({ element: target });
      } catch (e) {
        if (e?.code === 'unavailable' || e?.code === 'not_granted' || e?.code === 'capability_disabled') {
          document.querySelectorAll('[data-comment-for]').forEach((b) => (b.hidden = true));
        }
      }
    });
  });
}

build();
setupTheme();
setupComments();
