public class Main {
    static int n;
    public static void main(String[] args) {
        Act s=new Act(){
            public void go(int k){
                n=n+k;
            }
        };
        s.go(2);
        s.go(3);
        if(n==5){
            System.out.println("MARK1");
        }
    }
}
interface Act{void go(int k);}
