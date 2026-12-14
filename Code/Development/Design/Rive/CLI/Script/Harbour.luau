type Sky = { sun: Paint, lake: Paint, shape: Path, phase: number }

local function advance(self: Sky, dt: number): boolean
    self.phase = (self.phase + dt) % 2
    return true
end

local function draw(self: Sky, renderer: Renderer)
    local p = self.shape
    local y = 56 + 70 * math.abs(self.phase - 1)
    p:reset()
    p:moveTo(Vector.xy(246, y))
    for i = 1, 96 do
        local theta = math.pi * i / 48
        p:lineTo(Vector.xy(214 + 32 * math.cos(theta), y + 32 * math.sin(theta)))
    end
    p:close()
    renderer:drawPath(p, self.sun)
    p:reset()
    p:moveTo(Vector.xy(0, 134))
    p:lineTo(Vector.xy(360, 134))
    p:lineTo(Vector.xy(360, 202))
    p:lineTo(Vector.xy(0, 202))
    p:close()
    renderer:drawPath(p, self.lake)
end

return function(context: Context): Layout<Sky>
    return {
        sun = Paint.with({ color = Color.rgb(255, 218, 133) }),
        lake = Paint.with({ color = Color.rgb(23, 54, 73) }),
        shape = Path.new(),
        phase = 0,
        advance = advance,
        draw = draw,
    }
end
