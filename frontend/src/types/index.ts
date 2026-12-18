export interface Page<T> { items: T[]; nextCursor: string | null }
export interface Participant { userId: string; name: string; city: string; imageUrl: string; wishlistComplete: boolean; organizer: boolean }
export interface Profile { name: string; city: string; imageUrl: string; interests: string[]; hobbies: string[] }
export interface Wishlist { giftIdeas: string[]; categories: string[]; colors: string[]; hobbies: string[]; brands: string[]; avoid: string[]; urls: string[]; notes: string }
export interface GroupSummary { groupId: string; name: string; budget: number; currency: string; exchangeDate: string; status: Status; organizer: boolean; participantCount: number; wishlistsComplete: number; myWishlistComplete: boolean }
export type Status = 'OPEN' | 'LOCKED' | 'DRAWN';
export interface Group { groupId: string; name: string; description: string; budget: number; currency: string; exchangeDate: string; registrationDeadline: string; location: string; status: Status; assignmentVersion: number; organizer: boolean; participating: boolean; participants: Participant[]; myProfile: Profile | null }
export interface Assignment { version: number; recipient: Participant; profile: Profile; wishlist: Wishlist; budget: number; currency: string; exchangeDate: string }
export interface ExclusionRule { ruleId: string; giverId: string; recipientId: string }
export interface Notification { id: string; groupId: string; type: string; message: string; createdAt: string; read: boolean }
