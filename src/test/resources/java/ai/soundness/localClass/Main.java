public class Main {
    static int n;
    public static void main(String[] args) {
        class L{int v; void go(){
                n=8;
                v=2;
        }}
        L l=new L();
        l.go();
        if(n==8){
            System.out.println("MARK1");
        }
        if(l.v==2){
            System.out.println("MARK2");
        }
    }
}
