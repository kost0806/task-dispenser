// 스토리용 예시 데이터. 기준 시각: 2026-12-01(화) 14:32.
// 점수는 실제 순서 정하기 규칙(core/Dispenser.kt) 규칙으로 계산한 값이다.

export const NOW_LABEL = '12월 1일 (화) 14:32';

export const SNOOZE_OPTIONS = [
  { key: '30m', label: '30분 뒤', hint: '15:02' },
  { key: '2h', label: '2시간 뒤', hint: '16:32' },
  { key: 'tonight', label: '오늘 저녁 7시', hint: '19:00' },
  { key: 'tomorrow', label: '내일 아침 9시', hint: '12/2 09:00' },
];

/** 마감이 다가오는 할 일 (지금 할 일 1순위). 75 + 120·e^(−3.5/36) ≈ 184 */
export const DUE_SOON = {
  kind: 'task',
  level: 4,
  title: '분기 보고서 제출',
  meta: [
    { icon: 'flag', text: '마감 오늘 18:00 · 3시간 28분 남음', urgent: false },
    { icon: 'timer', text: '60분 예상' },
  ],
  reasons: [
    { points: 109, label: '마감까지 3시간' },
    { points: 75, label: '우선순위 높음' },
  ],
  score: 184,
  issuedAt: '14:32',
  waiting: 4,
  snoozeOptions: SNOOZE_OPTIONS,
};

/** 일정 시각이 된 할 일. 30 + 200 = 230 */
export const SCHEDULE_NOW = {
  kind: 'task',
  level: 2,
  title: '팀 주간 회의',
  meta: [
    { icon: 'calendar', text: '일정 오늘 14:30' },
    { icon: 'timer', text: '30분 예상' },
  ],
  reasons: [
    { points: 200, label: '지금 일정 (14:30)' },
    { points: 30, label: '우선순위 낮음' },
  ],
  score: 230,
  status: 'now',
  issuedAt: '14:32',
  waiting: 5,
  snoozeOptions: SNOOZE_OPTIONS,
};

/** 마감이 지난 할 일. 50 + 150 = 200 */
export const OVERDUE = {
  kind: 'task',
  level: 3,
  title: '건강보험료 납부',
  meta: [{ icon: 'flag', text: '마감 어제 23:59 · 14시간 지남', urgent: true }],
  reasons: [
    { points: 150, label: '마감 지남 (14시간)' },
    { points: 50, label: '우선순위 보통' },
  ],
  score: 200,
  status: 'overdue',
  issuedAt: '14:32',
  waiting: 4,
  snoozeOptions: SNOOZE_OPTIONS,
};

/** 오래 묵은 해야하는데. 25 + 6일×8 = 73 */
export const SHOULD_DO = {
  kind: 'should_do',
  level: 3,
  title: '운동해야 하는데',
  meta: [
    { icon: 'clock', text: '마지막으로 한 지 6일' },
    { icon: 'check', text: '지금까지 4번' },
  ],
  reasons: [
    { points: 48, label: '마지막으로 한 지 6일' },
    { points: 25, label: '해야하는데 · 우선순위 보통' },
  ],
  score: 73,
  issuedAt: '14:32',
  waiting: 2,
  snoozeOptions: SNOOZE_OPTIONS,
};

/** 피클이 넣어서 확인이 필요한 할 일. 75 + 120·e^(−5.5/36) ≈ 178 */
export const FROM_PICKLE = {
  kind: 'task',
  level: 4,
  title: '주말 부산 KTX 예매',
  note: '토요일 오전 출발, 일요일 저녁 귀경',
  meta: [{ icon: 'flag', text: '마감 오늘 20:00 · 5시간 28분 남음' }],
  reasons: [
    { points: 103, label: '마감까지 5시간' },
    { points: 75, label: '우선순위 높음' },
  ],
  score: 178,
  status: 'review',
  source: 'pickle',
  issuedAt: '14:32',
  waiting: 4,
  snoozeOptions: SNOOZE_OPTIONS,
};

export const QUEUE = [
  { rank: 2, title: '세금계산서 발행', level: 5, meta: '기한 없음', score: 100 },
  { rank: 3, title: '운동해야 하는데', level: 3, meta: '해야하는데 · 6일째', score: 73 },
  { rank: 4, title: '엄마한테 전화', level: 3, meta: '기한 없음', score: 50 },
];

export const UPCOMING = [{ rank: '', title: '치과', level: 3, meta: '일정 내일 14:00 · 60분', score: '' }];

export const LIST_TASKS = [
  { title: '주말 부산 KTX 예매', level: 4, meta: '마감 오늘 20:00', needsReview: true, source: 'pickle' },
  { title: '분기 보고서 제출', level: 4, meta: '마감 오늘 18:00 · 60분' },
  { title: '팀 주간 회의', level: 2, meta: '일정 오늘 14:30' },
  { title: '세금계산서 발행', level: 5, meta: '기한 없음' },
  { title: '치과', level: 3, meta: '일정 내일 14:00' },
  { title: '책장 정리', level: 1, meta: '기한 없음' },
];

export const LIST_SHOULD_DO = [
  { title: '운동해야 하는데', kind: 'should_do', level: 3, meta: '마지막 6일 전 · 4번 함' },
  { title: '책 좀 읽어야 되는데', kind: 'should_do', level: 2, meta: '아직 안 해봄', needsReview: true, source: 'share' },
  { title: '언젠가 기타 배우고 싶다', kind: 'should_do', level: 1, meta: '아직 안 해봄' },
];

export const LIST_FINISHED = [
  { title: '건강검진 예약', level: 4, meta: '어제 완료', state: 'done' },
  { title: '운동해야 하는데', kind: 'should_do', level: 3, meta: '그만둔 다짐', state: 'dropped' },
  { title: '택배 반품 접수', level: 2, meta: '11/28(토) 완료', state: 'done' },
];

export const DEVICES = [
  { name: 'pickle', kind: 'web', lastUsed: '오늘 14:20', since: '11/30(월)', current: true },
  { name: '내 폰', kind: 'api', lastUsed: '오늘 14:31', since: '11/29(일)' },
  { name: '회사 노트북', kind: 'web', lastUsed: '11/27(금) 18:02', since: '11/20(금)' },
];

// ------------------------------------------------------------------ 시안 B · 가챠
// 14:32 기준 실제 규칙으로 계산: 1등 200 → 폭 max(15, 20) = 20 → 180점 이상이 후보(3개).
export const GACHA_CANDIDATES = [
  {
    title: '건강보험료 납부', kind: 'task', level: 3, score: 200, status: 'overdue',
    meta: [{ icon: 'flag', text: '마감 어제 23:59 · 14시간 지남', urgent: true }],
    reasons: [{ points: 150, label: '마감 지남 (14시간)' }, { points: 50, label: '우선순위 보통' }],
    snoozeOptions: SNOOZE_OPTIONS,
  },
  {
    title: '주말 부산 KTX 예매', kind: 'task', level: 5, score: 192, status: 'review', source: 'pickle',
    note: '토요일 오전 출발, 일요일 저녁 귀경',
    meta: [{ icon: 'flag', text: '마감 오늘 23:59 · 9시간 27분 남음' }],
    reasons: [{ points: 100, label: '우선순위 최우선' }, { points: 92, label: '마감까지 9시간' }],
    snoozeOptions: SNOOZE_OPTIONS,
  },
  {
    title: '분기 보고서 제출', kind: 'task', level: 4, score: 184,
    meta: [{ icon: 'flag', text: '마감 오늘 18:00 · 3시간 28분 남음' }, { icon: 'timer', text: '60분 예상' }],
    reasons: [{ points: 109, label: '마감까지 3시간' }, { points: 75, label: '우선순위 높음' }],
    snoozeOptions: SNOOZE_OPTIONS,
  },
  { title: '견적서 회신', kind: 'task', level: 4, score: 175, meta: [{ icon: 'flag', text: '마감 오늘 21:00' }], reasons: [{ points: 100, label: '마감까지 6시간' }, { points: 75, label: '우선순위 높음' }], snoozeOptions: SNOOZE_OPTIONS },
  { title: '세금계산서 발행', kind: 'task', level: 5, score: 100, meta: [], reasons: [{ points: 100, label: '우선순위 최우선' }], snoozeOptions: SNOOZE_OPTIONS },
  { title: '운동해야 하는데', kind: 'should_do', level: 3, score: 73, meta: [{ icon: 'clock', text: '마지막으로 한 지 6일' }], reasons: [{ points: 48, label: '마지막으로 한 지 6일' }, { points: 25, label: '해야하는데 · 우선순위 보통' }], snoozeOptions: SNOOZE_OPTIONS },
  { title: '엄마한테 전화', kind: 'task', level: 3, score: 50, meta: [], reasons: [{ points: 50, label: '우선순위 보통' }], snoozeOptions: SNOOZE_OPTIONS },
  { title: '언젠가 기타 배우고 싶다', kind: 'should_do', level: 1, score: 29, meta: [{ icon: 'clock', text: '3일째 마음만' }], reasons: [{ points: 24, label: '3일째 마음만' }, { points: 5, label: '해야하는데 · 우선순위 언젠가' }], snoozeOptions: SNOOZE_OPTIONS },
  { title: '책장 정리', kind: 'task', level: 1, score: 10, meta: [], reasons: [{ points: 10, label: '우선순위 언젠가' }], snoozeOptions: SNOOZE_OPTIONS },
];

/** 후보 3개와 확률 (점수 비례: 200·192·184 / 576). */
export const GACHA_POOL = [
  { title: '건강보험료 납부', kind: 'task', level: 3, score: 200, odds: 35 },
  { title: '주말 부산 KTX 예매', kind: 'task', level: 5, score: 192, odds: 33 },
  { title: '분기 보고서 제출', kind: 'task', level: 4, score: 184, odds: 32 },
];

export const GACHA_DRAWN = { ...GACHA_CANDIDATES[2], pool: GACHA_POOL, drawnAt: '14:32', rerollsLeft: 2 };
export const GACHA_DRAWN_PICKLE = { ...GACHA_CANDIDATES[1], pool: GACHA_POOL, drawnAt: '14:32', rerollsLeft: 1 };
export const GACHA_FIXED = { ...SCHEDULE_NOW, pool: [{ title: SCHEDULE_NOW.title, level: 2, score: 230, odds: 100 }], drawnAt: '14:32', rerollsLeft: 0 };
export const GACHA_SHOULD_DO = {
  ...SHOULD_DO,
  pool: [
    { title: '운동해야 하는데', kind: 'should_do', level: 3, score: 73, odds: 53 },
    { title: '엄마한테 전화', kind: 'task', level: 3, score: 65, odds: 47 },
  ],
  drawnAt: '20:10',
  rerollsLeft: 2,
};

export const GACHA_REMAINING = GACHA_CANDIDATES.filter((c) => c.title !== '분기 보고서 제출').map(({ level, kind }) => ({ level, kind }));
