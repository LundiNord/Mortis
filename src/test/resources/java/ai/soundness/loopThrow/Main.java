public class Main {
    public static void main(String[] args) {
        int n=0;
        try{
            for(int i=0;i<5;i++){
                n=i;
                if(i==args.length){
                    throw new RuntimeException();
                }
            }
        }catch(RuntimeException e){
            if(n==1){
                System.out.println("MARK1");
            }
            if(n==0){
                System.out.println("MARK2");
            }
        }
    }
}
