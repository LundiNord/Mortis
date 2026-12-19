public class Main {
    public static void main(String[] args) {
        try{
            throw new RuntimeException("m");
        }catch(RuntimeException e){
            if(e.getMessage().equals("m")){
                System.out.println("MARK1");
            }
            if(e instanceof RuntimeException){
                System.out.println("MARK2");
            }
        }
    }
}
