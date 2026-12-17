varying vec2 coord;
void main(){
    coord=vec2(uv.x,1.-uv.y);
    gl_Position=vec4(position.xy,0.,1.);
}
