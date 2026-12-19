public class Main {
    public static void main(String[] args) {
        n();
    }
    static int k;
    static void n(){
        try{
            g();
        }catch(RuntimeException e){
            if(k==5){
                System.out.println("MARK1");
            }
        }
    }
    static void g(){
        try{
            throw new RuntimeException();
        }finally{
            k=5;
        }
    }
}
