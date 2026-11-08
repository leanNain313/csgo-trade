import dayjs from 'dayjs'
import type { Chart } from 'klinecharts'
import { TRADE_COOLDOWN_DAYS } from '@/utils/tradeCooldown'

const CANDLE_PANE = 'candle_pane'
const CD_OVERLAY_ID = 'kline-prev-cd-line'

export type KlineMarkOptions = {
  ma: boolean
  boll: boolean
  cd: boolean
  lastTime?: number | null
  lastClose?: number | null
}

/** 在主图上按开关绘制均线、布林线和上一根 CD 线。CD 线在最后一根往前一个交易冷却周期。 */
export const syncKlineMarks = (chart: Chart, options: KlineMarkOptions) => {
  chart.removeIndicator({ name: 'MA', paneId: CANDLE_PANE })
  chart.removeIndicator({ name: 'BOLL', paneId: CANDLE_PANE })
  if (options.ma) {
    chart.createIndicator({
      name: 'MA',
      calcParams: [5, 10, 20, 30],
      paneId: CANDLE_PANE
    }, true)
  }
  if (options.boll) {
    chart.createIndicator({
      name: 'BOLL',
      calcParams: [20, 2],
      paneId: CANDLE_PANE
    }, true)
  }
  chart.removeOverlay({ id: CD_OVERLAY_ID })
  if (!options.cd || options.lastTime == null || options.lastClose == null) return
  const cdTs = dayjs(options.lastTime).subtract(TRADE_COOLDOWN_DAYS, 'day').valueOf()
  chart.createOverlay({
    name: 'verticalStraightLine',
    id: CD_OVERLAY_ID,
    lock: true,
    points: [{ timestamp: cdTs, value: options.lastClose }],
    styles: {
      line: { color: '#1677ff', style: 'dashed', size: 1 }
    }
  })
}
