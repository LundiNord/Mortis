public class Main {
    static int n;
    int m;
    class I{
        void hit(){
            m=3;
            n=2;
        }
    }
    void go(){
        new I().hit();
        if(m==3){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
    public static void main(String[] args) {
        new Main().go();
    }
}
