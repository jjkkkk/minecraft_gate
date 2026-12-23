package cgmap;

/** GUI units relative to the same panel origin for drawing and input. */
public record BagLayout(int base,int extra,boolean folded) {
    public int extension(){return 18+18*base;}
    public int header(){return extension()+18*extra;}
    public int player(){return header()+(folded?28:46);}
    public int height(){return player()+82;}
    public int y(int slot){
        int k=slot-9*(base+1);
        if(k>=0)return player()+(k<27?18*(k/9):58);
        return slot<base*9?18+18*(slot/9):folded?-4096:header()+13;
    }
    public int hit(int x,int y){
        int row=y-extension()+1;
        return x<7||x>=169||row<0||row>=18*extra?-1:45+row/18*9+(x-7)/18;
    }
}
