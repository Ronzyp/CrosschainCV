import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { GraphChart, HeatmapChart, LinesChart, SankeyChart, ScatterChart } from 'echarts/charts'
import { GraphicComponent, GridComponent, LegendComponent, TitleComponent, TooltipComponent, VisualMapComponent } from 'echarts/components'

use([
  CanvasRenderer,
  GraphChart,
  HeatmapChart,
  LinesChart,
  SankeyChart,
  ScatterChart,
  GraphicComponent,
  GridComponent,
  TooltipComponent,
  TitleComponent,
  VisualMapComponent,
  LegendComponent,
])
