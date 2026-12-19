public class Main {
    public static void main(String[] args) {
        new Z().f(1);
        new Z().f(2);
    }
}
class Z{
    void f(int n){
        if(n==1){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
