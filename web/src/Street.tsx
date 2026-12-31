const [WHITE, CREAM, ORANGE, RUST, ICE, NAVY] = ['#ffffff', '#ffe9da', '#ff7a38', '#c9511f', '#cfe2fb', '#143f78']

interface Building {
  x: number
  width: number
  height: number
  wall: string
  roof: string
  /** A house has a gable; the others are flat. */
  house?: boolean
  columns: number
  rows: number
  stars?: number
}

const GROUND = 400
const BUILDINGS: Building[] = [
  { x: -30, width: 170, height: 250, wall: ORANGE, roof: RUST, columns: 3, rows: 4 },
  { x: 150, width: 180, height: 130, wall: WHITE, roof: NAVY, house: true, columns: 2, rows: 1, stars: 4 },
  { x: 345, width: 135, height: 215, wall: ICE, roof: NAVY, columns: 2, rows: 4 },
  { x: 495, width: 200, height: 285, wall: CREAM, roof: RUST, columns: 4, rows: 5 },
  { x: 720, width: 190, height: 140, wall: ORANGE, roof: NAVY, house: true, columns: 2, rows: 1, stars: 5 },
  { x: 930, width: 150, height: 245, wall: WHITE, roof: NAVY, columns: 3, rows: 4 },
  { x: 1095, width: 175, height: 125, wall: CREAM, roof: RUST, house: true, columns: 2, rows: 1, stars: 3 },
  { x: 1290, width: 180, height: 270, wall: ICE, roof: NAVY, columns: 3, rows: 5 },
]
const FAR = [
  [0, 90, 210], [120, 70, 290], [200, 110, 240], [330, 80, 330], [430, 100, 260], [560, 70, 350], [660, 120, 280],
  [800, 80, 340], [890, 100, 250], [1010, 70, 320], [1100, 120, 270], [1240, 80, 345], [1340, 110, 255],
]
const TREES = [[335, 40], [708, 46], [1082, 38], [1284, 32]]
const STAR = 'M0-9 2.6-3 9-2.4 4.2 1.9 5.6 8.3 0 4.9-5.6 8.3-4.2 1.9-9-2.4-2.6-3z'

/** A street where the houses tell their ratings, like the bubble-shaped house of the logo. */
export const Street = () => (
  <svg className="street" viewBox="0 0 1440 440" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
    <g fill="#ffffff" opacity=".13">
      {FAR.map(([x, width, height]) => <rect key={x} x={x} y={GROUND - height} width={width} height={height} />)}
    </g>
    {TREES.map(([x, size]) => (
      <g key={x}>
        <rect x={x - 3} y={GROUND - size * 1.6} width="6" height={size * 1.6} fill="#0d2c55" />
        <ellipse cx={x} cy={GROUND - size * 2} rx={size * 0.72} ry={size} fill="#2c8f77" />
        <path d={`M${x} ${GROUND - size * 3}a${size * 0.72} ${size} 0 0 1 0 ${size * 2}z`} fill="#1f7561" />
      </g>
    ))}
    {BUILDINGS.map((building) => <Facade key={building.x} {...building} />)}
    <rect y={GROUND} width="1440" height="40" fill="#0d2c55" />
    <rect y={GROUND} width="1440" height="5" fill="#ffffff" opacity=".25" />
  </svg>
)

function Facade({ x, width, height, wall, roof, house, columns, rows, stars }: Building) {
  const top = GROUND - height
  const middle = x + width / 2
  const gap = width / columns
  const rowHeight = house ? 0 : (height - 70) / rows
  return (
    <g>
      <rect x={x} y={top} width={width} height={height} fill={wall} />
      <rect x={x + width * 0.72} y={top} width={width * 0.28} height={height} fill="#0d2c55" opacity=".1" />
      {house ? (
        <path d={`M${x - 16} ${top + 6} ${middle} ${top - 72} ${x + width + 16} ${top + 6}z`} fill={roof} />
      ) : (
        <rect x={x - 6} y={top - 10} width={width + 12} height="14" fill={roof} />
      )}
      {Array.from({ length: rows * columns }, (_, index) => {
        const [column, row] = [index % columns, Math.floor(index / columns)]
        const size = house ? 38 : Math.min(26, gap * 0.55)
        const left = house ? x + (column ? width - 26 - size : 26) : x + gap * (column + 0.5) - size / 2
        const y = house ? top + 34 : top + 18 + row * rowHeight
        const lit = (index * 7 + x) % 3 === 0
        return (
          <g key={index}>
            <rect x={left} y={y} width={size} height={house ? size : size * 1.15} rx="2" fill={lit ? '#ffd27a' : '#1d528f'} />
            <rect x={left - 3} y={y + (house ? size : size * 1.15)} width={size + 6} height="4" fill="#0d2c55" opacity=".25" />
          </g>
        )
      })}
      <path d={`M${middle - 15} ${GROUND}v-44a15 15 0 0 1 30 0v44z`} fill={house && wall === ORANGE ? WHITE : roof} />
      {stars && (
        <g transform={`translate(${middle} ${top - 122})`}>
          <path d="M-62-24a12 12 0 0 1 12-12H50a12 12 0 0 1 12 12V6a12 12 0 0 1-12 12H10L0 32-10 18h-40A12 12 0 0 1-62 6z" fill="#fff" />
          {[1, 2, 3, 4, 5].map((star) => (
            <path key={star} d={STAR} transform={`translate(${(star - 3) * 21} -9)`} fill={star <= stars ? '#f59a0b' : '#d5dde8'} />
          ))}
        </g>
      )}
    </g>
  )
}
