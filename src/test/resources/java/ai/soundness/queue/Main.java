public class Main {
    public static void main(String[] args) {
        java.util.Queue<Integer> q=new java.util.LinkedList<>();
        q.add(1);
        q.add(2);
        if(q.peek()==1){
            System.out.println("MARK1");
        }
        if(q.poll()==1){
            System.out.println("MARK2");
        }
        if(q.size()==1){
            System.out.println("MARK3");
        }
    }
}
