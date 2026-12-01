// core(Kotlin Multiplatform)의 JS 빌드. npm run core 가 web/src/td-core 로 복사해 둔다.
import { TdCore } from './td-core/td-core.mjs';

export const core = TdCore.getInstance();
export const J = (v) => JSON.stringify(v);
