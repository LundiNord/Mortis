public class Main {
    static void f(){
        throw new RuntimeException();
    }
    public static void main(String[] args) {
        int x=0;
        try{
            f();
            x=1;
        }catch(RuntimeException e){
            if(x==0){
                System.out.println("MARK1");
            }
        }
    }
}
