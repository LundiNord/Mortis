public class Main {
    static int f(){
        try{
            return 1;
        }finally{
            return 2;
        }
    }
    public static void main(String[] args) {
        if(f()==2){
            System.out.println("MARK1");
        }
    }
}
