// 한 페이지 스토리북: Storybook 과 같은 스토리 파일(src/stories)을 그대로 읽어 한 페이지에 모두 그린다.
// 아티팩트처럼 iframe·주소 이동을 쓰기 어려운 곳에서 리뷰·댓글용으로 쓴다.
import '../src/styles/tokens.css';
import '../src/styles/base.css';
import '../src/styles/components.css';
import '../src/styles/variants.css';
import '../src/styles/widget.css';
import '../src/styles/storybook.css';
import './showcase.css';
import { enhance, icon, esc } from '../src/components/index.js';
import introMdx from '../src/docs/Introduction.mdx?raw';

const modules = import.meta.glob('../src/stories/*.stories.js', { eager: true });
const sources = import.meta.glob('../src/stories/*.stories.js', { eager: true, query: '?raw', import: 'default' });

// 리뷰 순서: 화면 → 컴포넌트 → 파운데이션
const SECTIONS = [
  { name: '시안', groups: [{ title: '시안/홈 화면 위젯', slug: 'widget' }, { title: '시안/뽑기 전', slug: 'variants', screens: true }] },
  { name: '화면', groups: [{ title: '화면', slug: 'screens', screens: true }] },
  { name: '컴포넌트', groups: [
    { title: '컴포넌트/뽑기 기계', slug: 'machine' },
    { title: '컴포넌트/뽑은 캡슐', slug: 'draw' },
    { title: '컴포넌트/캡슐과 우선순위', slug: 'capsule' },
    { title: '컴포넌트/목록', slug: 'lists' },
    { title: '컴포넌트/버튼', slug: 'buttons' },
    { title: '컴포넌트/입력', slug: 'fields' },
    { title: '컴포넌트/기기 연결', slug: 'pairing' },
    { title: '컴포넌트/뼈대와 안내', slug: 'shell' },
  ] },
  { name: '파운데이션', groups: [{ title: '파운데이션', slug: 'foundations' }] },
];
const GROUPS = SECTIONS.flatMap((sec) => sec.groups.map((g) => ({ ...g, section: sec.name })));
const groupName = (title) => title.split('/')[1] ?? title;

const QUESTIONS = [
  { id: 'q-name', text: '앱 이름: 알맹이(추천), 딸깍, 오늘의 캡슐, 뭐 나올까, 할일 뽑기 중에서 골라 주세요. 지금 이름 "지금 뭐해?"를 그대로 써도 돼요.' },
  { id: 'q-owner', text: '보안 규칙에서 주인을 내 구글 계정 하나로 못박을까요? 남이 로그인해서 무료 한도를 써 버리는 걸 막아요.' },
];

// 정한 것 (댓글이 달린 자리라 id 를 그대로 둔다)
const DECIDED = [
  { id: 'q-color', text: '캡슐 색', answer: '등급색(골드)으로 확정했어요. 회색·초록·파랑·보라·골드라서 최우선이 오류 빨강과 겹치지 않아요.' },
  { id: 'q-variant', text: '디자인 언어', answer: 'E(지금 디자인 + 대원칙)로 정했어요. 실제 화면 전체에 반영했고, 시안 A~D는 기록으로 남겨 뒀어요.' },
  { id: 'q-reroll', text: '다시 뽑기 횟수', answer: '하루 2번. 한 번 뽑을 때마다가 아니라 하루 기준이고, 서울 자정에 다시 채워져요.' },
  { id: 'q-odds', text: '확률·점수 공개', answer: '화면에는 간단히. "왜 이렇게 나왔나요?"를 누르면 후보·확률·점수를 다이얼로그로 보여줘요.' },
  { id: 'q-capture', text: '넣기 입구', answer: '"캡슐 넣기" 버튼 하나만. 앱 화면 안의 "한 줄로 넣기" 칸은 뺐어요(봇 웹에는 남아요).' },
  { id: 'q-widget-complete', text: '위젯의 완료', answer: '확인 창 없이 바로 끝내고, 30분 동안(또는 다음에 뽑을 때까지) "되돌리기"를 보여줘요. 앱에 그대로 만들었어요.' },
  { id: 'q-widget-sizes', text: '위젯 크기', answer: '2×2·4×2·4×1 세 가지. 다시 뽑기는 4×2 에만 있고, 못 쓰면 그 자리가 미루기(앱을 열어 메뉴를 펼침)예요.' },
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
  root.querySelectorAll('[for],[aria-labelledby],[aria-describedby],[data-td-target],[data-td-clear],[data-td-dialog]').forEach((el) => {
    for (const attr of ['for', 'aria-labelledby', 'aria-describedby', 'data-td-target', 'data-td-clear', 'data-td-dialog']) {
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
      <div class="sb-theme" role="group" aria-label="대비">
        <button type="button" data-contrast-set="normal">기본 대비</button>
        <button type="button" data-contrast-set="more">고대비</button>
      </div>
    </div>
  </header>
  <div class="sb-layout">
    <nav class="sb-nav" aria-label="스토리 목록">
      <a href="#intro">소개</a>
      ${SECTIONS.map((sec) => `<p class="sb-nav__section">${esc(sec.name)}</p>${groups
        .filter((g) => g.section === sec.name)
        .map((g) => `<a href="#${g.slug}">${esc(groupName(g.title))}<span>${g.stories.length}</span></a>`)
        .join('')}`).join('')}
    </nav>
    <main class="sb-main" id="sb-main"></main>
  </div>`;

  const main = app.querySelector('#sb-main');

  const intro = document.createElement('section');
  intro.className = 'sb-intro';
  intro.id = 'intro';
  intro.innerHTML = `
    <p class="sb-eyebrow">디자인 시스템 v0.3 · 스토리 ${storyCount}개</p>
    <h1>지금 뭐해? 스토리북</h1>
    <p class="sb-lede">컨셉은 뽑기로 정했어요. 점수가 비슷한 할 일 중 하나가 캡슐로 나오고, 캡슐 색과 별이 중요도예요. 화면은 흰 바탕 한 면이고 카드로 나누지 않아요. 여백과 글자 크기, 가는 선으로만 묶었어요. 고칠 곳이 보이면 그 자리에 의견을 남겨 주세요.</p>
    <p class="sb-lede"><a href="#widget">홈 화면 위젯</a>을 시안대로 앱에 만들었어요. 앱을 열지 않고 홈 화면에서 바로 뽑고 끝내요. 크기 셋(2×2·4×2·4×1), 상태 열 가지, 글자 크게.</p>
    <p class="sb-lede"><a href="#variants">시안</a>에 "뽑기 전" 화면을 요즘 디자인 언어 넷으로 그려 뒀어요. <a href="#machine">뽑기 체험</a>에서 손잡이를 돌려 실제 규칙대로 뽑아 볼 수 있어요. 웹 화면(<a href="#screens-web-now">봇 웹</a>)은 AI 비서 전용이라 애니메이션·그림 없이 평범한 폼과 표만 있어요. 앱은 구글 계정으로 들어오고, 피클은 앱에서 만든 8자리 코드로 연결해요. 서버 없이 Firebase 무료 구성으로 돌아가요.</p>
    <section class="sb-questions" aria-labelledby="sb-q-title">
      <h2 id="sb-q-title">정해 주실 것</h2>
      <ol>${QUESTIONS.map((q) => `<li id="${q.id}" data-comment-target><p>${esc(q.text)}</p>${commentButton(q.id, '답 남기기')}</li>`).join('')}</ol>
      <h2>정한 것</h2>
      <ul class="sb-decided">${DECIDED.map((q) => `<li id="${q.id}" data-comment-target><p><strong>${esc(q.text)}</strong> ${esc(q.answer)}</p></li>`).join('')}</ul>
    </section>
    <details class="sb-principles"><summary>디자인 원칙 읽기</summary><div class="sb-prose">${mdToHtml(introMdx)}</div></details>`;
  main.append(intro);

  for (const g of groups) {
    const section = document.createElement('section');
    section.className = `sb-group sb-group--${g.slug}`;
    section.id = g.slug;
    const desc = g.meta.parameters?.docs?.description?.component;
    section.innerHTML = `<header class="sb-group__head"><p class="sb-eyebrow">${esc(g.section)}</p><h2>${esc(groupName(g.title))}</h2>${desc ? `<p class="sb-group__desc">${esc(desc)}</p>` : ''}</header><div class="sb-stories"></div>`;
    const list = section.querySelector('.sb-stories');
    for (const story of g.stories) {
      const id = `${g.slug}-${kebab(story.exportName)}`;
      const card = document.createElement('article');
      card.className = 'sb-story';
      if (g.screens) card.classList.add(story.parameters?.layout === 'fullscreen' ? 'sb-story--wide' : 'sb-story--phone');
      card.id = id;
      card.setAttribute('data-comment-target', '');
      const note = story.parameters?.docs?.description?.story;
      card.innerHTML = `<header class="sb-story__head"><h3>${esc(story.name ?? story.exportName)}</h3><a class="sb-story__link" href="#${id}" aria-label="이 스토리 주소">#</a>${commentButton(id)}</header>${note ? `<p class="sb-story__note">${esc(note)}</p>` : ''}`;
      card.append(renderStory(g.meta, story, id));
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
  // 대비: 기본 / 고대비 (시안은 고대비 버전이 있다)
  const applyContrast = (v) => {
    root.dataset.contrast = v === 'more' ? 'more' : 'normal';
    document.querySelectorAll('[data-contrast-set]').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.contrastSet === root.dataset.contrast)));
  };
  applyContrast('normal');
  document.querySelectorAll('[data-contrast-set]').forEach((b) => b.addEventListener('click', () => applyContrast(b.dataset.contrastSet)));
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
