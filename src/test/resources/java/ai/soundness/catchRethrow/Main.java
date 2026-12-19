public class Main {
    public static void main(String[] args) {
        int x=0;
        try{
            try{
                Integer.parseInt(args[0]);
            }catch(RuntimeException e){
                x=3;
                throw new IllegalStateException();
            }
        }catch(IllegalStateException e){
            if(x==3){
                System.out.println("MARK1");
            }
        }
    }
}
