public class Main {
    public static void main(String[] args) {
        int x=0;
        try{
            try{
                x=1;
                Integer.parseInt("z");
                x=2;
            }finally{
                x=x+10;
            }
        }catch(RuntimeException e){
            if(x==11){
                System.out.println("MARK1");
            }
        }
    }
}
