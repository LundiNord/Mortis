public class Main {
    static int n;
    static void f(){
        try{
            throw new RuntimeException();
        }catch(RuntimeException e){
            n=1;
            throw new IllegalStateException();
        }finally{
            n=n+10;
        }
    }
    public static void main(String[] args) {
        try{
            f();
        }catch(IllegalStateException e){
            if(n==11){
                System.out.println("MARK1");
            }
        }
    }
}
